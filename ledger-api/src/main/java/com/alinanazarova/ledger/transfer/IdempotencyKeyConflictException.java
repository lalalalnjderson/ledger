package com.alinanazarova.ledger.transfer;

public class IdempotencyKeyConflictException extends RuntimeException {

    public IdempotencyKeyConflictException(String key) {
        super("Idempotency key " + key + " was already used for a different request");
    }
}