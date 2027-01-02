package com.virtualwallet.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, Long> {

    @Query(value = """
            SELECT * FROM outbox_events
            WHERE status IN ('PENDING', 'FAILED')
              AND next_retry_at <= :now
            ORDER BY id
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEventEntity> lockNextBatch(@Param("now") Instant now,
                                          @Param("batchSize") int batchSize);

    @Modifying
    @Query("""
            UPDATE OutboxEventEntity e
            SET e.status = 'PUBLISHED',
                e.publishedAt = :publishedAt,
                e.lastError = NULL
            WHERE e.id = :id
            """)
    int markPublished(@Param("id") Long id, @Param("publishedAt") Instant publishedAt);

    @Modifying
    @Query("""
            UPDATE OutboxEventEntity e
            SET e.status = 'FAILED',
                e.retryCount = e.retryCount + 1,
                e.lastError = :error,
                e.nextRetryAt = :nextRetryAt
            WHERE e.id = :id
            """)
    int markForRetry(@Param("id") Long id,
                     @Param("error") String error,
                     @Param("nextRetryAt") Instant nextRetryAt);

    @Modifying
    @Query("""
            UPDATE OutboxEventEntity e
            SET e.status = 'FAILED',
                e.lastError = :error
            WHERE e.id = :id
            """)
    int markPermanentFailure(@Param("id") Long id, @Param("error") String error);

    @Modifying
    @Query("UPDATE OutboxEventEntity e SET e.status = 'PROCESSING' WHERE e.id IN :ids")
    int markProcessing(@Param("ids") List<Long> ids);
}