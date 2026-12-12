package com.virtual.wallet.ledger.application;

import com.virtual.wallet.shared.domain.Money;

public record PostTransferCommand(
        String idempotencyKey,
        Long fromAccountId,
        Long toAccountId,
        Money amount
) {
}
