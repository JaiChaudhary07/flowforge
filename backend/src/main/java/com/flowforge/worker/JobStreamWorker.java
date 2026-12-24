package com.flowforge.worker;

import com.flowforge.job.Job;
import com.flowforge.job.JobRepository;
import com.flowforge.job.JobStatus;
import com.flowforge.monitoring.JobEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class JobStreamWorker {

    private static final Logger log = LoggerFactory.getLogger(JobStreamWorker.class);

    private final StringRedisTemplate redisTemplate;
    private final JobRepository jobRepository;
    private final JobExecutorRegistry executorRegistry;
    private final JobEventPublisher eventPublisher;
    private final String consumerName = "worker-" + UUID.randomUUID().toString().substring(0, 8);

    @Value("${flowforge.streams.high}") private String highStream;
    @Value("${flowforge.streams.default}") private String defaultStream;
    @Value("${flowforge.streams.low}") private String lowStream;
    @Value("${flowforge.streams.dlq}") private String dlqStream;
    @Value("${flowforge.streams.consumer-group}") private String consumerGroup;

    public JobStreamWorker(
            StringRedisTemplate redisTemplate,
            JobRepository jobRepository,
            JobExecutorRegistry executorRegistry,
            JobEventPublisher eventPublisher
    ) {
        this.redisTemplate = redisTemplate;
        this.jobRepository = jobRepository;
        this.executorRegistry = executorRegistry;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 1000)
    public void pollStreams() {
        List<String> streamsByPriority = List.of(highStream, defaultStream, lowStream);
        for (String stream : streamsByPriority) {
            processStream(stream);
        }
    }

    private void processStream(String stream) {
        @SuppressWarnings("unchecked")
        List<MapRecord<String, Object, Object>> records = redisTemplate.opsForStream().read(
                Consumer.from(consumerGroup, consumerName),
                StreamReadOptions.empty().count(5).block(Duration.ofMillis(100)),
                StreamOffset.create(stream, ReadOffset.lastConsumed())
        );

        if (records == null || records.isEmpty()) {
            return;
        }

        for (MapRecord<String, Object, Object> record : records) {
            String jobIdStr = String.valueOf(record.getValue().get("jobId"));
            UUID jobId = UUID.fromString(jobIdStr);
            try {
                executeJob(jobId);
                redisTemplate.opsForStream().acknowledge(stream, consumerGroup, record.getId());
            } catch (Exception ex) {
                handleFailure(jobId, stream, record, ex);
            }
        }
    }

    private void executeJob(UUID jobId) throws Exception {
        Job job = jobRepository.findById(jobId).orElseThrow();
        if (job.getStatus() == JobStatus.CANCELLED) {
            return;
        }

        job.setStatus(JobStatus.RUNNING);
        job = jobRepository.save(job);
        eventPublisher.publish(job);
        log.info("[{}] Running job {} (type={}, priority={})", consumerName, jobId, job.getType(), job.getPriority());

        long startedAt = System.currentTimeMillis();
        String result = executorRegistry.execute(job);
        long elapsedMs = System.currentTimeMillis() - startedAt;

        job.setResult(result);
        job.setLastError(null);
        job.setDurationMs(elapsedMs);
        job.setStatus(JobStatus.COMPLETED);
        job = jobRepository.save(job);
        eventPublisher.publish(job);
        log.info("[{}] Completed job {} in {}ms", consumerName, jobId, elapsedMs);
    }

    void handleFailure(UUID jobId, String stream, MapRecord<String, Object, Object> record, Exception ex) {
        jobRepository.findById(jobId).ifPresent(job -> {
            int attempts = job.getRetryCount() + 1;
            job.setRetryCount(attempts);
            job.setLastError(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());

            if (attempts >= job.getMaxRetries()) {
                job.setStatus(JobStatus.DLQ);
                redisTemplate.opsForStream().add(MapRecord.create(dlqStream, Map.of(
                        "jobId", jobId.toString(),
                        "reason", ex.getMessage() != null ? ex.getMessage() : "Unknown error"
                )));
                log.error("[{}] Job {} moved to DLQ after {} attempts", consumerName, jobId, attempts);
            } else {
                job.setStatus(JobStatus.PENDING);
                redisTemplate.opsForStream().add(MapRecord.create(stream, Map.of(
                        "jobId", jobId.toString(),
                        "type", job.getType()
                )));
                log.warn("[{}] Retrying job {} (attempt {}/{})", consumerName, jobId, attempts, job.getMaxRetries());
            }
            Job saved = jobRepository.save(job);
            eventPublisher.publish(saved);
        });

        redisTemplate.opsForStream().acknowledge(stream, consumerGroup, record.getId());
    }
}
