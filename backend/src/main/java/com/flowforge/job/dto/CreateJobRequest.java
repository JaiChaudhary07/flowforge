package com.flowforge.job.dto;

import com.flowforge.job.JobPriority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateJobRequest(
        @NotBlank(message = "type is required")
        @Size(max = 100, message = "type must be at most 100 characters")
        String type,

        String payload,

        JobPriority priority,

        @Min(value = 0, message = "maxRetries must be >= 0")
        @Max(value = 10, message = "maxRetries must be <= 10")
        Integer maxRetries
) {
}
