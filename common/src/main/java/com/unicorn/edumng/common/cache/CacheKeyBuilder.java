package com.unicorn.edumng.common.cache;

public final class CacheKeyBuilder {

    private static final String SEPARATOR = ":";

    private CacheKeyBuilder() {}

    public static String cockpit(String tenantId) {
        return String.join(SEPARATOR, "cockpit", tenantId);
    }

    public static String cockpit(String tenantId, String resourceId) {
        return String.join(SEPARATOR, "cockpit", tenantId, resourceId);
    }

    public static String ai(String feature, String inputHash) {
        return String.join(SEPARATOR, "ai", feature, inputHash);
    }

    public static String subscription(String tenantId, String subscriptionId) {
        return String.join(SEPARATOR, "subscription", tenantId, subscriptionId);
    }

    public static String idempotency(String key) {
        return String.join(SEPARATOR, "idempotency", key);
    }

    public static String session(String sessionId) {
        return String.join(SEPARATOR, "session", sessionId);
    }
}
