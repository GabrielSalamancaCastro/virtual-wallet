package com.virtualwallet.domain.outbox;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public class OutboxEvent {

    private final Long id;
    private final String aggregateType;
    private final UUID aggregateId;
    private final String eventType;
    private final String payload;
    private OutboxStatus status;
    private int retryCount;
    private Instant nextRetryAt;
    private String lastError;
    private final Instant createdAt;
    private Instant publishedAt;

    @Builder
    private OutboxEvent(Long id,
                        String aggregateType,
                        UUID aggregateId,
                        String eventType,
                        String payload,
                        OutboxStatus status,
                        int retryCount,
                        Instant nextRetryAt,
                        String lastError,
                        Instant createdAt,
                        Instant publishedAt) {
        this.id = id;
        this.aggregateType = Objects.requireNonNull(aggregateType, "aggregateType must not be null");
        this.aggregateId = Objects.requireNonNull(aggregateId, "aggregateId must not be null");
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.payload = Objects.requireNonNull(payload, "payload must not be null");
        this.status = status == null ? OutboxStatus.PENDING : status;
        this.retryCount = retryCount;
        this.nextRetryAt = nextRetryAt == null ? Instant.now() : nextRetryAt;
        this.lastError = lastError;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.publishedAt = publishedAt;
    }

    public static OutboxEvent pending(String aggregateType,
                                      UUID aggregateId,
                                      String eventType,
                                      String payload) {
        Instant now = Instant.now();
        return OutboxEvent.builder()
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .eventType(eventType)
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .nextRetryAt(now)
                .createdAt(now)
                .build();
    }

    public void markProcessing() {
        if (status != OutboxStatus.PENDING && status != OutboxStatus.FAILED) {
            throw new IllegalStateException("cannot mark processing from status " + status);
        }
        this.status = OutboxStatus.PROCESSING;
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lastError = null;
    }

    public void markForRetry(String error, Instant nextRetryAt) {
        this.status = OutboxStatus.FAILED;
        this.retryCount++;
        this.lastError = error;
        this.nextRetryAt = nextRetryAt;
    }

    public void markPermanentFailure(String error) {
        this.status = OutboxStatus.FAILED;
        this.lastError = error;
    }
}
