package com.virtual.wallet.ledger.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface TransactionJpaRepository extends JpaRepository<TransactionJpaEntity, Long> {
    Optional<TransactionJpaEntity> findByExternalId(UUID externalId);
    Optional<TransactionJpaEntity> findByIdempotencyKey(String idempotencyKey);
}