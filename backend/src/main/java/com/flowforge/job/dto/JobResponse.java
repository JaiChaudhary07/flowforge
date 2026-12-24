package com.flowforge.job.dto;

import com.flowforge.job.Job;
import com.flowforge.job.JobPriority;
import com.flowforge.job.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        String type,
        String payload,
        JobPriority priority,
        JobStatus status,
        int retryCount,
        int maxRetries,
        String result,
        String lastError,
        Long durationMs,
        Instant createdAt,
        Instant updatedAt
) {
    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getType(),
                job.getPayload(),
                job.getPriority(),
                job.getStatus(),
                job.getRetryCount(),
                job.getMaxRetries(),
                job.getResult(),
                job.getLastError(),
                job.getDurationMs(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
