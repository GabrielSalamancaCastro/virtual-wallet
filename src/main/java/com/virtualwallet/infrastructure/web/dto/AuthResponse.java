package com.virtualwallet.infrastructure.web.dto;

import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UUID userId,
        String email) {

    public static AuthResponse of(String token, long ttl, UUID userId, String email) {
        return new AuthResponse(token, "Bearer", ttl, userId, email);
    }
}
