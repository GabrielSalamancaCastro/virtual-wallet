package com.virtual.wallet.shared.domain.exception;

public class UnbalancedTransactionException extends DomainException {

    public UnbalancedTransactionException(String message) {
        super("UNBALANCED_TRANSACTION", message);
    }

    public static UnbalancedTransactionException becauseAmountsDiffer(long debits, long credits) {
        return new UnbalancedTransactionException(
                "DEBIT=" + debits + " CREDIT=" + credits);
    }

    public static UnbalancedTransactionException becauseTooFewEntries(int size) {
        return new UnbalancedTransactionException(
                "Transaction must have at least 2 entries, got " + size);
    }

    public static UnbalancedTransactionException becauseNoAmount() {
        return new UnbalancedTransactionException("Transaction has no amount");
    }
}
