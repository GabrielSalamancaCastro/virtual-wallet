package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.DomainException;

public class WalletClosedException extends DomainException {
    public WalletClosedException(String message) {
        super(message);
    }
}
