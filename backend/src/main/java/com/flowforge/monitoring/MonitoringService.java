package com.flowforge.monitoring;

import com.flowforge.job.JobRepository;
import com.flowforge.job.JobStatus;
import com.flowforge.monitoring.dto.QueueMetricsResponse;
import com.flowforge.monitoring.dto.StreamInfoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.Limit;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessagesSummary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MonitoringService {

    private final JobRepository jobRepository;
    private final StringRedisTemplate redisTemplate;

    @Value("${flowforge.streams.high}") private String highStream;
    @Value("${flowforge.streams.default}") private String defaultStream;
    @Value("${flowforge.streams.low}") private String lowStream;
    @Value("${flowforge.streams.dlq}") private String dlqStream;
    @Value("${flowforge.streams.consumer-group}") private String consumerGroup;

    public MonitoringService(JobRepository jobRepository, StringRedisTemplate redisTemplate) {
        this.jobRepository = jobRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional(readOnly = true)
    public QueueMetricsResponse getMetrics() {
        long pending = jobRepository.countByStatus(JobStatus.PENDING);
        long running = jobRepository.countByStatus(JobStatus.RUNNING);
        long completed = jobRepository.countByStatus(JobStatus.COMPLETED);
        long failed = jobRepository.countByStatus(JobStatus.FAILED);
        long cancelled = jobRepository.countByStatus(JobStatus.CANCELLED);
        long dlq = jobRepository.countByStatus(JobStatus.DLQ);
        long total = pending + running + completed + failed + cancelled + dlq;

        return new QueueMetricsResponse(
                total,
                pending,
                running,
                completed,
                failed,
                cancelled,
                dlq,
                streamLength(highStream),
                streamLength(defaultStream),
                streamLength(lowStream),
                streamLength(dlqStream)
        );
    }

    public List<StreamInfoResponse> getStreams() {
        return List.of(
                inspectStream("HIGH", highStream, true),
                inspectStream("DEFAULT", defaultStream, true),
                inspectStream("LOW", lowStream, true),
                inspectStream("DLQ", dlqStream, false)
        );
    }

    private StreamInfoResponse inspectStream(String name, String key, boolean hasGroup) {
        long length = streamLength(key);
        long pending = hasGroup ? pendingCount(key) : 0L;
        List<StreamInfoResponse.StreamEntry> entries = recentEntries(key, 8);
        return new StreamInfoResponse(name, key, length, pending, entries);
    }

    private long streamLength(String stream) {
        try {
            Long size = redisTemplate.opsForStream().size(stream);
            return size != null ? size : 0L;
        } catch (Exception ex) {
            return 0L;
        }
    }

    private long pendingCount(String stream) {
        try {
            PendingMessagesSummary summary = redisTemplate.opsForStream().pending(stream, consumerGroup);
            return summary != null ? summary.getTotalPendingMessages() : 0L;
        } catch (Exception ex) {
            return 0L;
        }
    }

    private List<StreamInfoResponse.StreamEntry> recentEntries(String stream, int limit) {
        try {
            List<MapRecord<String, Object, Object>> records = redisTemplate.opsForStream()
                    .reverseRange(stream, Range.unbounded(), Limit.limit().count(limit));
            if (records == null) {
                return List.of();
            }
            return records.stream().map(rec -> {
                Map<String, String> fields = new LinkedHashMap<>();
                rec.getValue().forEach((k, v) -> fields.put(String.valueOf(k), String.valueOf(v)));
                return new StreamInfoResponse.StreamEntry(rec.getId().getValue(), fields);
            }).toList();
        } catch (Exception ex) {
            return List.of();
        }
    }
}
