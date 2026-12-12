package com.virtual.wallet.ledger.domain.model;

import com.virtual.wallet.shared.domain.Direction;
import com.virtual.wallet.shared.domain.Money;

import java.time.Instant;
import java.util.Objects;

public final class LedgerEntry {

    private final Long id;
    private final Long transactionId;
    private final Long accountId;
    private final Direction direction;
    private final Money money;
    private final Instant createdAt;

    private LedgerEntry(Long id, Long transactionId, Long accountId,
                        Direction direction, Money money, Instant createdAt) {
        this.id = id;
        this.transactionId = Objects.requireNonNull(transactionId);
        this.accountId = Objects.requireNonNull(accountId);
        this.direction = Objects.requireNonNull(direction);
        this.money = Objects.requireNonNull(money);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public static LedgerEntry debit(Long txId, Long accountId, Money money) {
        return new LedgerEntry(null, txId, accountId, Direction.DEBIT, money, Instant.now());
    }

    public static LedgerEntry credit(Long txId, Long accountId, Money money) {
        return new LedgerEntry(null, txId, accountId, Direction.CREDIT, money, Instant.now());
    }

    /** Reconstrucción desde persistencia. */
    public static LedgerEntry restore(Long id, Long txId, Long accountId,
                                      Direction direction, Money money, Instant createdAt) {
        return new LedgerEntry(id, txId, accountId, direction, money, createdAt);
    }

    public LedgerEntry withId(Long newId) {
        return new LedgerEntry(newId, transactionId, accountId, direction, money, createdAt);
    }

    public Long getId() { return id; }
    public Long getTransactionId() { return transactionId; }
    public Long getAccountId() { return accountId; }
    public Direction getDirection() { return direction; }
    public Money getMoney() { return money; }
    public Instant getCreatedAt() { return createdAt; }

    public boolean isDebit() { return direction == Direction.DEBIT; }
    public boolean isCredit() { return direction == Direction.CREDIT; }
}
