package com.virtualwallet.domain.idempotency;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
public class IdempotencyRecord {

    private final IdempotencyKey key;
    private final String requestHash;
    private final Integer responseStatus;
    private final String responseBody;
    private final Instant lockedAt;
    private final Instant completedAt;
    private final Instant expiresAt;
    private final Instant createdAt;

    @Builder
    private IdempotencyRecord(IdempotencyKey key,
                              String requestHash,
                              Integer responseStatus,
                              String responseBody,
                              Instant lockedAt,
                              Instant completedAt,
                              Instant expiresAt,
                              Instant createdAt) {
        this.key = Objects.requireNonNull(key, "key must not be null");
        this.requestHash = Objects.requireNonNull(requestHash, "requestHash must not be null");
        this.responseStatus = responseStatus;
        this.responseBody = responseBody;
        this.lockedAt = lockedAt;
        this.completedAt = completedAt;
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public static IdempotencyRecord lock(IdempotencyKey key, String requestHash, Instant expiresAt) {
        Instant now = Instant.now();
        return IdempotencyRecord.builder()
                .key(key)
                .requestHash(requestHash)
                .lockedAt(now)
                .expiresAt(expiresAt)
                .createdAt(now)
                .build();
    }

    public boolean isCompleted() {
        return completedAt != null;
    }

    public boolean isExpired(Instant now) {
        return expiresAt.isBefore(now);
    }

    public boolean isInFlight(Instant now) {
        return lockedAt != null
                && completedAt == null
                && !isExpired(now);
    }

    public boolean matchesPayload(String otherHash) {
        return requestHash.equals(otherHash);
    }
}
