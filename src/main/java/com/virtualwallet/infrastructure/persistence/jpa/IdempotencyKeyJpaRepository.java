package com.virtualwallet.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface IdempotencyKeyJpaRepository extends JpaRepository<IdempotencyKeyEntity, String> {

    @Modifying
    @Query(value = """
            INSERT INTO idempotency_keys
                (idempotency_key, request_hash, locked_at, expires_at, created_at)
            VALUES
                (:key, :requestHash, :lockedAt, :expiresAt, :createdAt)
            ON CONFLICT (idempotency_key) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("key") String key,
                       @Param("requestHash") String requestHash,
                       @Param("lockedAt") Instant lockedAt,
                       @Param("expiresAt") Instant expiresAt,
                       @Param("createdAt") Instant createdAt);

    @Modifying
    @Query("""
            UPDATE IdempotencyKeyEntity e
            SET e.responseStatus = :status,
                e.responseBody = :body,
                e.completedAt = :completedAt
            WHERE e.idempotencyKey = :key
            """)
    int markCompleted(@Param("key") String key,
                      @Param("status") int status,
                      @Param("body") String body,
                      @Param("completedAt") Instant completedAt);
}
