package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.Currency;
import com.virtualwallet.domain.shared.Money;
import lombok.Builder;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;

@Getter
public class Wallet {

    private final WalletId id;
    private final UUID userId;
    private final String walletNumber;
    private final Currency currency;
    private Money balance;
    private WalletStatus status;
    private long version;

    @Builder
    private Wallet(WalletId id,
                   UUID userId,
                   String walletNumber,
                   Currency currency,
                   Money balance,
                   WalletStatus status,
                   long version) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.userId = userId;
        this.walletNumber = Objects.requireNonNull(walletNumber, "walletNumber must not be null");
        this.currency = Objects.requireNonNull(currency, "currency must not be null");
        this.balance = Objects.requireNonNull(balance, "balance must not be null");
        this.status = status == null ? WalletStatus.ACTIVE : status;
        this.version = version;
        if (balance.currency() != currency) {
            throw new IllegalArgumentException(
                    "balance currency " + balance.currency() + " does not match wallet currency " + currency);
        }
    }

    public static Wallet createNew(UUID userId, String walletNumber, Currency currency) {
        return Wallet.builder()
                .id(WalletId.newId())
                .userId(userId)
                .walletNumber(walletNumber)
                .currency(currency)
                .balance(Money.zero(currency))
                .status(WalletStatus.ACTIVE)
                .version(0)
                .build();
    }

    public void debit(Money amount) {
        requireActive();
        requirePositiveAmount(amount);
        requireSameCurrency(amount);
        if (balance.isLessThan(amount)) {
            throw new InsufficientFundsException(
                    "wallet " + id + " has insufficient funds: balance=" + balance + ", requested=" + amount);
        }
        this.balance = balance.subtract(amount);
        this.version++;
    }

    public void credit(Money amount) {
        requireActive();
        requirePositiveAmount(amount);
        requireSameCurrency(amount);
        this.balance = balance.add(amount);
        this.version++;
    }

    public void suspend() {
        if (status == WalletStatus.CLOSED) {
            throw new WalletClosedException("cannot suspend a closed wallet");
        }
        this.status = WalletStatus.SUSPENDED;
    }

    public void close() {
        if (!balance.isZero()) {
            throw new WalletNotEmptyException("cannot close wallet with non-zero balance: " + balance);
        }
        this.status = WalletStatus.CLOSED;
    }

    private void requireActive() {
        if (status != WalletStatus.ACTIVE) {
            throw new WalletNotActiveException("wallet " + id + " is not active: " + status);
        }
    }

    private void requirePositiveAmount(Money amount) {
        Objects.requireNonNull(amount, "amount must not be null");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }

    private void requireSameCurrency(Money amount) {
        if (amount.currency() != currency) {
            throw new IllegalArgumentException(
                    "amount currency " + amount.currency() + " does not match wallet currency " + currency);
        }
    }
}