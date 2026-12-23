package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.DomainException;

public class WalletNotActiveException extends DomainException {
    public WalletNotActiveException(String message) {
        super(message);
    }
}
