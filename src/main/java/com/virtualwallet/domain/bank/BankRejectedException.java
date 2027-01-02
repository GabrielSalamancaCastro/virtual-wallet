package com.virtualwallet.domain.bank;

import com.virtualwallet.domain.shared.DomainException;

public class BankRejectedException extends DomainException {

    public BankRejectedException(String message) {
        super(message);
    }
}
