package com.flowforge.auth;

import com.flowforge.auth.dto.ApiKeyResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiKeyServiceTest {

    @Mock
    private ApiKeyRepository apiKeyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApiKeyService apiKeyService;

    @Test
    void createAndAuthenticateApiKeyHashesRawKey() {
        User owner = new User();
        owner.setEmail("dev@flowforge.local");
        owner.setName("Dev");
        when(apiKeyRepository.save(any(ApiKey.class))).thenAnswer(inv -> inv.getArgument(0));

        ApiKeyResponse created = apiKeyService.createKey(owner, "Local CLI");

        assertNotNull(created.rawKey());
        assertTrue(created.rawKey().startsWith("ff_live_"));
        assertTrue(created.active());

        ApiKey stored = new ApiKey();
        stored.setKeyHash(ApiKeyService.sha256Hex(created.rawKey()));
        stored.setActive(true);
        when(apiKeyRepository.findByKeyHashAndActiveTrue(stored.getKeyHash()))
                .thenReturn(Optional.of(stored));
        when(userRepository.findById(any())).thenReturn(Optional.of(owner));

        Optional<User> authUser = apiKeyService.authenticate(created.rawKey());
        assertTrue(authUser.isPresent());
        assertEquals("dev@flowforge.local", authUser.get().getEmail());
    }
}
