package com.virtualwallet.domain.ledger;

import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.TransferId;
import com.virtualwallet.domain.wallet.WalletId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
public class LedgerEntry {

    public enum EntryType {
        DEBIT,
        CREDIT
    }

    private final Long id;
    private final TransferId transferId;
    private final WalletId walletId;
    private final EntryType entryType;
    private final Money amount;
    private final Money balanceAfter;
    private final Instant createdAt;

    @Builder
    private LedgerEntry(Long id,
                        TransferId transferId,
                        WalletId walletId,
                        EntryType entryType,
                        Money amount,
                        Money balanceAfter,
                        Instant createdAt) {
        this.id = id;
        this.transferId = Objects.requireNonNull(transferId, "transferId must not be null");
        this.walletId = Objects.requireNonNull(walletId, "walletId must not be null");
        this.entryType = Objects.requireNonNull(entryType, "entryType must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        this.balanceAfter = Objects.requireNonNull(balanceAfter, "balanceAfter must not be null");
        this.createdAt = createdAt == null ? Instant.now() : createdAt;

        if (!amount.isPositive()) {
            throw new IllegalArgumentException("ledger amount must be positive: " + amount);
        }
    }

    public static LedgerEntry debit(TransferId transferId, WalletId walletId, Money amount, Money balanceAfter) {
        return LedgerEntry.builder()
                .transferId(transferId)
                .walletId(walletId)
                .entryType(EntryType.DEBIT)
                .amount(amount)
                .balanceAfter(balanceAfter)
                .build();
    }

    public static LedgerEntry credit(TransferId transferId, WalletId walletId, Money amount, Money balanceAfter) {
        return LedgerEntry.builder()
                .transferId(transferId)
                .walletId(walletId)
                .entryType(EntryType.CREDIT)
                .amount(amount)
                .balanceAfter(balanceAfter)
                .build();
    }
}