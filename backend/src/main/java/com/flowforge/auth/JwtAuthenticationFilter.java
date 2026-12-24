package com.flowforge.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-API-Key";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ApiKeyService apiKeyService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UserRepository userRepository,
            ApiKeyService apiKeyService
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.apiKeyService = apiKeyService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            String apiKeyHeader = request.getHeader(API_KEY_HEADER);
            if (apiKeyHeader != null && !apiKeyHeader.isBlank()) {
                apiKeyService.authenticate(apiKeyHeader)
                        .ifPresent(user -> setAuthentication(user, request));
            } else {
                String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    String token = authHeader.substring(7).trim();
                    if (token.startsWith(ApiKeyService.KEY_PREFIX)) {
                        apiKeyService.authenticate(token)
                                .ifPresent(user -> setAuthentication(user, request));
                    } else if (jwtService.isValid(token)) {
                        String email = jwtService.extractEmail(token);
                        userRepository.findByEmail(email)
                                .ifPresent(user -> setAuthentication(user, request));
                    }
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private void setAuthentication(User user, HttpServletRequest request) {
        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        var authToken = new UsernamePasswordAuthenticationToken(user, null, authorities);
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }
}
