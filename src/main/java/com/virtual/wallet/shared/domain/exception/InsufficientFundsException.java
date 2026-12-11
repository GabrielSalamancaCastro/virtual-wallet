package com.virtual.wallet.shared.domain.exception;

public class InsufficientFundsException extends DomainException {
    public InsufficientFundsException(Long accountId) {
        super("INSUFFICIENT_FUNDS", "Insufficient funds in account " + accountId);
    }
}
