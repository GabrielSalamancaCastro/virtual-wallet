package com.virtualwallet.domain.wallet;

import com.virtualwallet.domain.shared.DomainException;

public class WalletNotEmptyException extends DomainException {
    public WalletNotEmptyException(String message) {
        super(message);
    }
}
