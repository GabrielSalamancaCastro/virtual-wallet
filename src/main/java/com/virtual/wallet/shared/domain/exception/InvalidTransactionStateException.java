package com.virtual.wallet.shared.domain.exception;

public class InvalidTransactionStateException extends DomainException {

    public InvalidTransactionStateException(String currentState) {
        super("INVALID_STATE", "Transaction is not PENDING: " + currentState);
    }
}
