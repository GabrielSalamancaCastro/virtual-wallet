package com.virtualwallet.domain.idempotency;

import com.virtualwallet.domain.shared.DomainException;

import java.util.Objects;

public record IdempotencyKey(String value) {

    public IdempotencyKey {
        Objects.requireNonNull(value, "idempotency key must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidIdempotencyKeyException("idempotency key must not be blank");
        }
        if (trimmed.length() > 255) {
            throw new InvalidIdempotencyKeyException("idempotency key must be <= 255 chars");
        }
        value = trimmed;
    }

    public static IdempotencyKey of(String value) {
        return new IdempotencyKey(value);
    }

    public static class InvalidIdempotencyKeyException extends DomainException {
        public InvalidIdempotencyKeyException(String message) {
            super(message);
        }
    }
}
