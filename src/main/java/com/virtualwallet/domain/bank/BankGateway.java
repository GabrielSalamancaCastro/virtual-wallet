package com.virtualwallet.domain.bank;

import com.virtualwallet.domain.shared.Money;
import com.virtualwallet.domain.transfer.TransferId;

public interface BankGateway {

    /**
     * Send a transfer to the central bank for settlement.
     * Returns a bank reference on success.
     * Throws BankRejectedException for permanent failures (4xx).
     * Throws BankUnavailableException for transient failures (5xx/timeout) -> retry.
     */
    BankSubmissionResult submitTransfer(TransferId transferId, Money amount, String receiverReference);

    record BankSubmissionResult(String bankReference) {}
}