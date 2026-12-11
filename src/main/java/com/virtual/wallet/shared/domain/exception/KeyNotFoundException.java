package com.virtual.wallet.shared.domain.exception;

public class KeyNotFoundException extends DomainException {
    public KeyNotFoundException(String type, String value) {
        super("KEY_NOT_FOUND", "Key not found: " + type + "=" + value);
    }
}