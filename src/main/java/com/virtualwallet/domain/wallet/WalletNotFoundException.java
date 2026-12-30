package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.DomainException;

public class WalletNotFoundException extends DomainException {

    public WalletNotFoundException(String message) {
        super(message);
    }
}
