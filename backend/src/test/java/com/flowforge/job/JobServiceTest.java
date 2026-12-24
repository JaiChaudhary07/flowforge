package com.flowforge.job;

import com.flowforge.job.dto.CreateJobRequest;
import com.flowforge.job.dto.JobResponse;
import com.flowforge.monitoring.JobEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private StreamOperations<String, Object, Object> streamOperations;
    @Mock
    private JobEventPublisher eventPublisher;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        jobService = new JobService(jobRepository, redisTemplate, eventPublisher);
        ReflectionTestUtils.setField(jobService, "highStream", "flowforge:jobs:high");
        ReflectionTestUtils.setField(jobService, "defaultStream", "flowforge:jobs:default");
        ReflectionTestUtils.setField(jobService, "lowStream", "flowforge:jobs:low");
    }

    @Test
    @SuppressWarnings("unchecked")
    void submitJobSavesEnqueuesAndPublishes() {
        when(redisTemplate.opsForStream()).thenReturn(streamOperations);
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(UUID.randomUUID());
            return j;
        });

        JobResponse response = jobService.submitJob(
                new CreateJobRequest("email", "{\"to\":\"a@b.com\"}", JobPriority.HIGH, 4)
        );

        assertNotNull(response.id());
        assertEquals("email", response.type());
        assertEquals(JobPriority.HIGH, response.priority());
        assertEquals(JobStatus.PENDING, response.status());
        assertEquals(4, response.maxRetries());
        verify(streamOperations).add(any(MapRecord.class));
        verify(eventPublisher).publish(any(Job.class));
    }

    @Test
    void cancelCompletedJobThrowsConflict() {
        UUID id = UUID.randomUUID();
        Job job = new Job();
        job.setId(id);
        job.setStatus(JobStatus.COMPLETED);
        when(jobRepository.findById(id)).thenReturn(Optional.of(job));

        assertThrows(IllegalStateException.class, () -> jobService.cancelJob(id));
    }

    @Test
    @SuppressWarnings("unchecked")
    void retryDlqJobResetsCountAndReenqueues() {
        UUID id = UUID.randomUUID();
        Job job = new Job();
        job.setId(id);
        job.setType("report");
        job.setPriority(JobPriority.LOW);
        job.setStatus(JobStatus.DLQ);
        job.setRetryCount(3);
        when(jobRepository.findById(id)).thenReturn(Optional.of(job));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));
        when(redisTemplate.opsForStream()).thenReturn(streamOperations);

        JobResponse response = jobService.retryJob(id);

        assertEquals(JobStatus.PENDING, response.status());
        assertEquals(0, response.retryCount());
        verify(streamOperations).add(any(MapRecord.class));
        verify(eventPublisher).publish(job);
    }
}
