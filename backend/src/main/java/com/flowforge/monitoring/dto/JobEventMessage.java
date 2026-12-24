package com.flowforge.monitoring.dto;

import com.flowforge.job.Job;
import com.flowforge.job.JobPriority;
import com.flowforge.job.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record JobEventMessage(
        UUID jobId,
        String type,
        JobPriority priority,
        JobStatus status,
        int retryCount,
        Instant timestamp
) {
    public static JobEventMessage from(Job job) {
        return new JobEventMessage(
                job.getId(),
                job.getType(),
                job.getPriority(),
                job.getStatus(),
                job.getRetryCount(),
                Instant.now()
        );
    }
}
