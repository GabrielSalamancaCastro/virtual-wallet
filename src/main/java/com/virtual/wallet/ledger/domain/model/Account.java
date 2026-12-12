package com.virtual.wallet.ledger.domain.model;

import com.virtual.wallet.shared.domain.Currency;
import com.virtual.wallet.shared.domain.Money;
import com.virtual.wallet.shared.domain.exception.InsufficientFundsException;

import java.time.Instant;
import java.util.Objects;

//Balance is a cache, the TRUE is on the book (LedgerEntry)
public final class Account {
    private final Long id;
    private final Long userId;
    private final String pspId;
    private final Currency currency;
    private Money balance;
    private final long version;
    private final Instant createdAt;
    private final Instant updatedAt;

    private Account(Long id, Long userId, String pspId, Currency currency,
                    Money balance, long version, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.userId = Objects.requireNonNull(userId);
        this.pspId = Objects.requireNonNull(pspId);
        this.currency = Objects.requireNonNull(currency);
        this.balance = Objects.requireNonNull(balance);
        this.version = version;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static Account create(Long userId, String pspId, Currency currency) {
        Instant now = Instant.now();
        return new Account(null, userId, pspId, currency,
                Money.of(0L, currency), 0L, now, now);
    }

    public static Account restore(Long id, Long userId, String pspId, Currency currency,
                                  Money balance, long version,
                                  Instant createdAt, Instant updatedAt) {
        return new Account(id, userId, pspId, currency, balance, version,
                createdAt, updatedAt);
    }

    public void debit(Money amount) {
        if (!balance.isGreaterOrEqualThan(amount)) {
            throw new InsufficientFundsException(id);
        }
        this.balance = balance.minus(amount);
    }

    public void credit(Money amount) {
        this.balance = balance.plus(amount);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getPspId() { return pspId; }
    public Currency getCurrency() { return currency; }
    public Money getBalance() { return balance; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
