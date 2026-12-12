package com.virtual.wallet.ledger.domain.port.outbound;

import com.virtual.wallet.ledger.domain.model.Transaction;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository {
    Transaction save(Transaction transaction);
    Optional<Transaction> findByExternalId(UUID externalId);
    Optional<Transaction> findByIdempotencyKey(String key);
}
