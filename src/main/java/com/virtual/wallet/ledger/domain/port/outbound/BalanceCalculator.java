package com.virtual.wallet.ledger.domain.port.outbound;

import com.virtual.wallet.shared.domain.Money;

/**
 * Calculate the real balance sum up the Ledger.
 * Use to verify that the cache in the Account is not lying.
 */
public interface BalanceCalculator {
    Money calculateFromLedger(Long accountId);
}
