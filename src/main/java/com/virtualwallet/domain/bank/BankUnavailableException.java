package com.virtualwallet.domain.bank;

import com.virtualwallet.domain.shared.DomainException;

public class BankUnavailableException extends DomainException {

    public BankUnavailableException(String message) {
        super(message);
    }

    public BankUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
