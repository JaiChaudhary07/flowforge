package com.flowforge.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {
    Optional<ApiKey> findByKeyHashAndActiveTrue(String keyHash);
    List<ApiKey> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<ApiKey> findByIdAndUserId(UUID id, UUID userId);
}
