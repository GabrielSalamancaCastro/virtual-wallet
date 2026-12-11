package com.virtual.wallet.shared.domain.exception;

public class AccountNotFoundException extends DomainException {
    public AccountNotFoundException(Long accountId) {
        super("ACCOUNT_NOT_FOUND", "Account not found: " + accountId);
    }
}
