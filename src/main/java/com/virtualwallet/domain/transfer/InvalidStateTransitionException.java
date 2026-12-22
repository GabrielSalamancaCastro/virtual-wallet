package com.virtualwallet.domain.transfer;

import com.virtualwallet.domain.shared.DomainException;

public class InvalidStateTransitionException extends DomainException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
