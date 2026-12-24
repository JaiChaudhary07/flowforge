package com.flowforge.auth.dto;

import com.flowforge.auth.ApiKey;

import java.time.Instant;
import java.util.UUID;

public record ApiKeyResponse(
        UUID id,
        String name,
        String keyPrefix,
        boolean active,
        Instant createdAt,
        Instant lastUsedAt,
        String rawKey
) {
    public static ApiKeyResponse from(ApiKey key) {
        return new ApiKeyResponse(
                key.getId(),
                key.getName(),
                key.getKeyPrefix(),
                key.isActive(),
                key.getCreatedAt(),
                key.getLastUsedAt(),
                null
        );
    }

    public static ApiKeyResponse created(ApiKey key, String rawKey) {
        return new ApiKeyResponse(
                key.getId(),
                key.getName(),
                key.getKeyPrefix(),
                key.isActive(),
                key.getCreatedAt(),
                key.getLastUsedAt(),
                rawKey
        );
    }
}
