package com.virtualwallet.domain.outbox;

import java.util.List;

public interface OutboxRepository {

    OutboxEvent save(OutboxEvent event);

    /**
     * Atomically fetch and lock the next batch of pending/failed events
     * whose next_retry_at <= now(). Uses SELECT ... FOR UPDATE SKIP LOCKED.
     * The caller must process them within the same transaction so the locks
     * are held until commit.
     */
    List<OutboxEvent> lockNextBatch(int batchSize);

    void markPublished(Long id);

    void markForRetry(Long id, String error, java.time.Instant nextRetryAt);

    void markPermanentFailure(Long id, String error);
}
