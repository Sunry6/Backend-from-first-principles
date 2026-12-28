package com.insure.learning.insurance.domain;

public class MissingIdempotencyKeyException extends RuntimeException {
    public MissingIdempotencyKeyException() { super("必须提供非空 Idempotency-Key"); }
}
