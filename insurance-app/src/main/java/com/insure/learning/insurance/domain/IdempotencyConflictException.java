package com.insure.learning.insurance.domain;

public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException() { super("同一幂等键不能提交不同内容"); }
}
