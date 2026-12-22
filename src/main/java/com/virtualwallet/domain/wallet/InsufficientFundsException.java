package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.DomainException;

public class InsufficientFundsException extends DomainException {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
