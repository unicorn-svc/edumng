package com.unicorn.edumng.common.security;

import java.util.UUID;

public final class CorrelationIdHolder {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private CorrelationIdHolder() {}

    public static String get() {
        return HOLDER.get();
    }

    public static void set(String correlationId) {
        HOLDER.set(correlationId);
    }

    public static String getOrGenerate() {
        String id = HOLDER.get();
        if (id == null) {
            id = UUID.randomUUID().toString();
            HOLDER.set(id);
        }
        return id;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
