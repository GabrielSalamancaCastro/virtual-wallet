package com.virtualwallet.application.idempotency;

import com.virtualwallet.domain.shared.DomainException;

public class IdempotencyConflictException extends DomainException {

    public IdempotencyConflictException(String message) {
        super(message);
    }
}
