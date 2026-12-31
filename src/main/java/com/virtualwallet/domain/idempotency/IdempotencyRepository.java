package com.virtualwallet.domain.idempotency;

import java.util.Optional;

public interface IdempotencyRepository {

    /**
     * Insert the record only if the key does not exist.
     * Returns true if inserted (we own the lock), false if a record already exists.
     */
    boolean insertIfAbsent(IdempotencyRecord record);

    Optional<IdempotencyRecord> findByKey(IdempotencyKey key);

    void markCompleted(IdempotencyKey key, int responseStatus, String responseBody);

    void deleteByKey(IdempotencyKey key);
}
