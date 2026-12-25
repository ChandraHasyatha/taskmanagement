package com.growfin.taskmanager.exception;

public class IdempotencyPayloadMismatchException extends RuntimeException {
    public IdempotencyPayloadMismatchException() {
        super("Idempotency-Key was already used with a different request body");
    }
}
