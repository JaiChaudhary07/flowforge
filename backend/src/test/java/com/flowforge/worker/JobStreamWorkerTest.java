package com.flowforge.worker;

import com.flowforge.job.Job;
import com.flowforge.job.JobRepository;
import com.flowforge.job.JobStatus;
import com.flowforge.monitoring.JobEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobStreamWorkerTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private StreamOperations<String, Object, Object> streamOperations;
    @Mock
    private JobRepository jobRepository;
    @Mock
    private JobExecutorRegistry executorRegistry;
    @Mock
    private JobEventPublisher eventPublisher;

    private JobStreamWorker worker;

    @BeforeEach
    void setUp() {
        worker = new JobStreamWorker(redisTemplate, jobRepository, executorRegistry, eventPublisher);
        ReflectionTestUtils.setField(worker, "highStream", "flowforge:jobs:high");
        ReflectionTestUtils.setField(worker, "defaultStream", "flowforge:jobs:default");
        ReflectionTestUtils.setField(worker, "lowStream", "flowforge:jobs:low");
        ReflectionTestUtils.setField(worker, "dlqStream", "flowforge:jobs:dlq");
        ReflectionTestUtils.setField(worker, "consumerGroup", "flowforge-workers");
        when(redisTemplate.opsForStream()).thenReturn(streamOperations);
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleFailureRetriesBeforeMaxRetries() {
        UUID id = UUID.randomUUID();
        Job job = new Job();
        job.setId(id);
        job.setType("email");
        job.setRetryCount(0);
        job.setMaxRetries(3);
        when(jobRepository.findById(id)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        MapRecord<String, Object, Object> record = MapRecord.create("flowforge:jobs:high", Map.<Object, Object>of("jobId", id.toString()))
                .withId(RecordId.of("1-0"));

        worker.handleFailure(id, "flowforge:jobs:high", record, new RuntimeException("boom"));

        assertEquals(1, job.getRetryCount());
        assertEquals(JobStatus.PENDING, job.getStatus());
        verify(streamOperations).add(any(MapRecord.class));
        verify(streamOperations).acknowledge("flowforge:jobs:high", "flowforge-workers", record.getId());
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleFailureMovesToDlqWhenMaxRetriesReached() {
        UUID id = UUID.randomUUID();
        Job job = new Job();
        job.setId(id);
        job.setType("email");
        job.setRetryCount(2);
        job.setMaxRetries(3);
        when(jobRepository.findById(id)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));

        MapRecord<String, Object, Object> record = MapRecord.create("flowforge:jobs:high", Map.<Object, Object>of("jobId", id.toString()))
                .withId(RecordId.of("2-0"));

        worker.handleFailure(id, "flowforge:jobs:high", record, new RuntimeException("fatal"));

        assertEquals(3, job.getRetryCount());
        assertEquals(JobStatus.DLQ, job.getStatus());
        verify(streamOperations).add(any(MapRecord.class));
        verify(streamOperations).acknowledge("flowforge:jobs:high", "flowforge-workers", record.getId());
    }
}
