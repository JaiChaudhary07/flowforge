package com.flowforge.common;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        Map<String, String> fields
) {
    public static ApiErrorResponse of(int status, String error) {
        return new ApiErrorResponse(Instant.now(), status, error, Map.of());
    }

    public static ApiErrorResponse validation(Map<String, String> fields) {
        return new ApiErrorResponse(Instant.now(), 400, "Validation failed", fields);
    }
}
