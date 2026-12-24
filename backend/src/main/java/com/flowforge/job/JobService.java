package com.flowforge.job;

import com.flowforge.common.ResourceNotFoundException;
import com.flowforge.job.dto.CreateJobRequest;
import com.flowforge.job.dto.JobResponse;
import com.flowforge.monitoring.JobEventPublisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final StringRedisTemplate redisTemplate;
    private final JobEventPublisher eventPublisher;

    @Value("${flowforge.streams.high}") private String highStream;
    @Value("${flowforge.streams.default}") private String defaultStream;
    @Value("${flowforge.streams.low}") private String lowStream;

    public JobService(
            JobRepository jobRepository,
            StringRedisTemplate redisTemplate,
            JobEventPublisher eventPublisher
    ) {
        this.jobRepository = jobRepository;
        this.redisTemplate = redisTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public JobResponse submitJob(CreateJobRequest request) {
        Job job = new Job();
        job.setType(request.type());
        job.setPayload(request.payload());
        job.setPriority(request.priority() != null ? request.priority() : JobPriority.DEFAULT);
        job.setMaxRetries(request.maxRetries() != null ? request.maxRetries() : 3);
        job.setStatus(JobStatus.PENDING);

        Job saved = jobRepository.save(job);
        afterCommit(() -> {
            enqueue(saved);
            eventPublisher.publish(saved);
        });
        return JobResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listJobs(JobStatus status) {
        return listJobs(status, null);
    }

    @Transactional(readOnly = true)
    public List<JobResponse> listJobs(JobStatus status, String query) {
        List<Job> jobs = status != null
                ? jobRepository.findByStatusOrderByCreatedAtDesc(status)
                : jobRepository.findAllByOrderByCreatedAtDesc();

        if (query != null && !query.isBlank()) {
            String needle = query.trim().toLowerCase();
            jobs = jobs.stream()
                    .filter(job ->
                            (job.getId() != null && job.getId().toString().toLowerCase().contains(needle))
                            || (job.getType() != null && job.getType().toLowerCase().contains(needle))
                            || (job.getPayload() != null && job.getPayload().toLowerCase().contains(needle))
                            || (job.getLastError() != null && job.getLastError().toLowerCase().contains(needle))
                    )
                    .toList();
        }

        return jobs.stream().map(JobResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(UUID id) {
        return JobResponse.from(findJob(id));
    }

    @Transactional
    public JobResponse cancelJob(UUID id) {
        Job job = findJob(id);
        if (job.getStatus() == JobStatus.COMPLETED || job.getStatus() == JobStatus.DLQ) {
            throw new IllegalStateException("Cannot cancel job in status " + job.getStatus());
        }
        job.setStatus(JobStatus.CANCELLED);
        Job saved = jobRepository.save(job);
        afterCommit(() -> eventPublisher.publish(saved));
        return JobResponse.from(saved);
    }

    @Transactional
    public JobResponse retryJob(UUID id) {
        Job job = findJob(id);
        if (job.getStatus() != JobStatus.FAILED && job.getStatus() != JobStatus.DLQ && job.getStatus() != JobStatus.CANCELLED) {
            throw new IllegalStateException("Only FAILED, DLQ, or CANCELLED jobs can be retried");
        }
        job.setStatus(JobStatus.PENDING);
        job.setRetryCount(0);
        job.setResult(null);
        job.setLastError(null);
        Job saved = jobRepository.save(job);
        afterCommit(() -> {
            enqueue(saved);
            eventPublisher.publish(saved);
        });
        return JobResponse.from(saved);
    }

    public void enqueue(Job job) {
        String stream = switch (job.getPriority()) {
            case HIGH -> highStream;
            case LOW -> lowStream;
            case DEFAULT -> defaultStream;
        };
        redisTemplate.opsForStream().add(MapRecord.create(stream, Map.of(
                "jobId", job.getId().toString(),
                "type", job.getType()
        )));
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private Job findJob(UUID id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + id));
    }
}
