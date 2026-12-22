package com.virtualwallet.domain.transfer;

import com.virtualwallet.domain.shared.DomainException;

public class InvalidTransferException extends DomainException {
    public InvalidTransferException(String message) {
        super(message);
    }
}
