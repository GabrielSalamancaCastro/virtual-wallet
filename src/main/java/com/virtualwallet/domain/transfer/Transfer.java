package com.virtualwallet.domain.transfer;

import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.wallet.WalletId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;

@Getter
public class Transfer {

    private final TransferId id;
    private final WalletId senderWalletId;
    private final WalletId receiverWalletId;
    private final Money amount;
    private final String description;
    private TransferStatus status;
    private String bankReference;
    private String failureReason;
    private final Instant createdAt;
    private Instant updatedAt;

    @Builder
    private Transfer(TransferId id,
                     WalletId senderWalletId,
                     WalletId receiverWalletId,
                     Money amount,
                     String description,
                     TransferStatus status,
                     String bankReference,
                     String failureReason,
                     Instant createdAt,
                     Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.senderWalletId = Objects.requireNonNull(senderWalletId, "senderWalletId must not be null");
        this.receiverWalletId = Objects.requireNonNull(receiverWalletId, "receiverWalletId must not be null");
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        this.description = description;
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.bankReference = bankReference;
        this.failureReason = failureReason;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = updatedAt == null ? createdAt : updatedAt;

        if (senderWalletId.equals(receiverWalletId)) {
            throw new InvalidTransferException("sender and receiver wallet must be different");
        }
        if (!amount.isPositive()) {
            throw new InvalidTransferException("amount must be positive: " + amount);
        }
    }

    public static Transfer reserve(WalletId senderWalletId,
                                   WalletId receiverWalletId,
                                   Money amount,
                                   String description) {
        Instant now = Instant.now();
        return Transfer.builder()
                .id(TransferId.newId())
                .senderWalletId(senderWalletId)
                .receiverWalletId(receiverWalletId)
                .amount(amount)
                .description(description)
                .status(TransferStatus.RESERVED)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void markSentToBank(String bankReference) {
        transitionTo(TransferStatus.SENT_TO_BANK);
        this.bankReference = Objects.requireNonNull(bankReference, "bankReference must not be null");
    }

    public void markSettled() {
        transitionTo(TransferStatus.SETTLED);
    }

    public void markFailed(String reason) {
        transitionTo(TransferStatus.FAILED);
        this.failureReason = reason;
    }

    public void markReversed(String reason) {
        transitionTo(TransferStatus.REVERSED);
        this.failureReason = reason;
    }

    private void transitionTo(TransferStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidStateTransitionException(
                    "cannot transition transfer " + id + " from " + status + " to " + next);
        }
        this.status = next;
        this.updatedAt = Instant.now();
    }
}
