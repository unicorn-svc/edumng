package com.unicorn.edumng.common.event;

public interface IdempotencyChecker {
    boolean isProcessed(String idempotencyKey);
    void markProcessed(String idempotencyKey);
}
