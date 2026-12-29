package com.virtualwallet.infrastructure.security;

import com.virtualwallet.domain.user.UserId;

import java.util.UUID;

public record AuthenticatedUser(UserId userId, String email) {

    public static AuthenticatedUser fromClaims(String subject, String email) {
        return new AuthenticatedUser(UserId.of(UUID.fromString(subject)), email);
    }
}
