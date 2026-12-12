package com.virtual.wallet.ledger.infrastructure.persistence;

import com.virtual.wallet.ledger.domain.model.LedgerEntry;
import com.virtual.wallet.ledger.domain.model.Transaction;
import com.virtual.wallet.ledger.domain.port.outbound.TransactionRepository;
import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Direction;
import com.virtual.wallet.shared.domain.Money;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class TransactionRepositoryAdapter implements TransactionRepository {

    private final TransactionJpaRepository txJpa;
    private final LedgerEntryJpaRepository entryJpa;

    public TransactionRepositoryAdapter(TransactionJpaRepository txJpa,
                                        LedgerEntryJpaRepository entryJpa) {
        this.txJpa = txJpa;
        this.entryJpa = entryJpa;
    }

    @Override
    public Transaction save(Transaction tx) {
        TransactionJpaEntity entity = new TransactionJpaEntity();
        entity.setExternalId(tx.getExternalId());
        entity.setIdempotencyKey(tx.getIdempotencyKey());
        entity.setStatus(tx.getStatus().name());
        entity.setCreatedAt(tx.getCreatedAt());
        entity.setCommittedAt(tx.getCommittedAt());

        TransactionJpaEntity saved = txJpa.save(entity);

        // persistir entradas con el id de transacción ya asignado
        for (LedgerEntry entry : tx.getEntries()) {
            LedgerEntryJpaEntity e = new LedgerEntryJpaEntity();
            e.setTransactionId(saved.getId());
            e.setAccountId(entry.getAccountId());
            e.setDirection(entry.getDirection().name());
            e.setAmountMinor(entry.getMoney().amountMinor());
            e.setCurrency(entry.getMoney().currency().name());
            e.setCreatedAt(entry.getCreatedAt());
            entryJpa.save(e);
        }

        return restore(saved);
    }

    @Override
    public Optional<Transaction> findByExternalId(UUID externalId) {
        return txJpa.findByExternalId(externalId).map(this::restore);
    }

    @Override
    public Optional<Transaction> findByIdempotencyKey(String key) {
        return txJpa.findByIdempotencyKey(key).map(this::restore);
    }

    private Transaction restore(TransactionJpaEntity e) {
        List<LedgerEntry> entries = entryJpa.findByTransactionId(e.getId()).stream()
                .map(this::toEntryDomain)
                .toList();

        return Transaction.restore(
                e.getId(),
                e.getExternalId(),
                e.getIdempotencyKey(),
                Transaction.Status.valueOf(e.getStatus()),
                e.getCreatedAt(),
                e.getCommittedAt(),
                entries
        );
    }

    private LedgerEntry toEntryDomain(LedgerEntryJpaEntity e) {
        Currency currency = Currency.valueOf(e.getCurrency());
        return LedgerEntry.restore(
                e.getId(),
                e.getTransactionId(),
                e.getAccountId(),
                Direction.valueOf(e.getDirection()),
                Money.of(e.getAmountMinor(), currency),
                e.getCreatedAt()
        );
    }
}
