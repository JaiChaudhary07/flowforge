package com.flowforge.monitoring.dto;

public record QueueMetricsResponse(
        long total,
        long pending,
        long running,
        long completed,
        long failed,
        long cancelled,
        long dlq,
        long highStreamLength,
        long defaultStreamLength,
        long lowStreamLength,
        long dlqStreamLength
) {
}
