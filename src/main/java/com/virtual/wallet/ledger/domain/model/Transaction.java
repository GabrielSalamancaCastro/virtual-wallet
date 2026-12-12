package com.virtual.wallet.ledger.domain.model;

import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.InvalidTransactionStateException;
import com.virtual.wallet.shared.domain.exception.UnbalancedTransactionException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class Transaction {

    public enum Status { PENDING, COMMITTED, FAILED, REVERSED }

    private final Long id;
    private final UUID externalId;
    private final String idempotencyKey;
    private Status status;
    private final Instant createdAt;
    private Instant committedAt;
    private final List<LedgerEntry> entries;

    private Transaction(Long id, UUID externalId, String idempotencyKey,
                        Status status, Instant createdAt, Instant committedAt,
                        List<LedgerEntry> entries) {
        this.id = id;
        this.externalId = Objects.requireNonNull(externalId);
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.committedAt = committedAt;
        this.entries = new ArrayList<>(entries);
    }

    public static Transaction create(String idempotencyKey) {
        return new Transaction(null, UUID.randomUUID(), idempotencyKey,
                Status.PENDING, Instant.now(), null, List.of());
    }

    public static Transaction restore(Long id, UUID externalId, String idempotencyKey,
                                      Status status, Instant createdAt, Instant committedAt,
                                      List<LedgerEntry> entries) {
        return new Transaction(id, externalId, idempotencyKey, status,
                createdAt, committedAt, entries);
    }

    public void postDebit(Long accountId, Money money) {
        ensurePending();
        entries.add(LedgerEntry.debit(id, accountId, money));
    }

    public void postCredit(Long accountId, Money money) {
        ensurePending();
        entries.add(LedgerEntry.credit(id, accountId, money));
    }

    public void commit() {
        ensurePending();
        if (entries.size() < 2) {
            throw UnbalancedTransactionException.becauseTooFewEntries(entries.size());
        }
        validateBalance();
        this.status = Status.COMMITTED;
        this.committedAt = Instant.now();
    }

    public void fail() {
        ensurePending();
        this.status = Status.FAILED;
    }

    public void validateBalance() {
        long debits = entries.stream()
                .filter(LedgerEntry::isDebit)
                .mapToLong(e -> e.getMoney().amountMinor())
                .sum();
        long credits = entries.stream()
                .filter(LedgerEntry::isCredit)
                .mapToLong(e -> e.getMoney().amountMinor())
                .sum();

        if (debits != credits) {
            throw UnbalancedTransactionException.becauseAmountsDiffer(debits, credits);
        }
        if (debits == 0) {
            throw UnbalancedTransactionException.becauseNoAmount();
        }
    }

    private void ensurePending() {
        if (status != Status.PENDING) {
            throw new InvalidTransactionStateException(status.name());
        }
    }

    public Long getId() { return id; }
    public UUID getExternalId() { return externalId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCommittedAt() { return committedAt; }
    public List<LedgerEntry> getEntries() { return Collections.unmodifiableList(entries); }
}