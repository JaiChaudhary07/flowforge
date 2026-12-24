package com.flowforge.auth;

import com.flowforge.auth.dto.ApiKeyResponse;
import com.flowforge.auth.dto.CreateApiKeyRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/api-keys")
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    public ApiKeyController(ApiKeyService apiKeyService) {
        this.apiKeyService = apiKeyService;
    }

    @GetMapping
    public List<ApiKeyResponse> list(@AuthenticationPrincipal User user) {
        return apiKeyService.listKeys(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiKeyResponse create(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CreateApiKeyRequest request
    ) {
        return apiKeyService.createKey(user, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        apiKeyService.revokeKey(user, id);
    }
}
