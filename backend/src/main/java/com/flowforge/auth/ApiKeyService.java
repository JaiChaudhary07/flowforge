package com.flowforge.auth;

import com.flowforge.auth.dto.ApiKeyResponse;
import com.flowforge.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ApiKeyService {

    public static final String KEY_PREFIX = "ff_live_";

    private final ApiKeyRepository apiKeyRepository;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public ApiKeyService(ApiKeyRepository apiKeyRepository, UserRepository userRepository) {
        this.apiKeyRepository = apiKeyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ApiKeyResponse createKey(User owner, String name) {
        byte[] randomBytes = new byte[18];
        secureRandom.nextBytes(randomBytes);
        String rawKey = KEY_PREFIX + HexFormat.of().formatHex(randomBytes);

        ApiKey key = new ApiKey();
        key.setName(name.trim());
        key.setKeyPrefix(rawKey.substring(0, 14) + "...");
        key.setKeyHash(sha256Hex(rawKey));
        key.setActive(true);
        key.setUserId(owner.getId());

        ApiKey saved = apiKeyRepository.save(key);
        return ApiKeyResponse.created(saved, rawKey);
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> listKeys(User owner) {
        return apiKeyRepository.findByUserIdOrderByCreatedAtDesc(owner.getId())
                .stream()
                .map(ApiKeyResponse::from)
                .toList();
    }

    @Transactional
    public void revokeKey(User owner, UUID keyId) {
        ApiKey key = apiKeyRepository.findByIdAndUserId(keyId, owner.getId())
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + keyId));
        key.setActive(false);
        apiKeyRepository.save(key);
    }

    @Transactional
    public Optional<User> authenticate(String rawKey) {
        if (rawKey == null || !rawKey.startsWith(KEY_PREFIX)) {
            return Optional.empty();
        }
        String hash = sha256Hex(rawKey.trim());
        Optional<ApiKey> match = apiKeyRepository.findByKeyHashAndActiveTrue(hash);
        if (match.isEmpty()) {
            return Optional.empty();
        }
        ApiKey key = match.get();
        key.setLastUsedAt(Instant.now());
        apiKeyRepository.save(key);
        return userRepository.findById(key.getUserId());
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash API key", ex);
        }
    }
}
