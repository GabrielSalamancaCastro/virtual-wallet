package com.virtualwallet.application.idempotency;

import com.virtualwallet.domain.shared.DomainException;

public class IdempotencyPayloadMismatchException extends DomainException {

    public IdempotencyPayloadMismatchException(String message) {
        super(message);
    }
}
