package com.unicorn.edumng.common.dto;

import java.time.Instant;
import java.util.UUID;

public record EventEnvelope<T>(
        String eventId,
        String eventType,
        String tenantId,
        String correlationId,
        Instant occurredAt,
        T payload
) {
    public static <T> EventEnvelope<T> of(String eventType, String tenantId, String correlationId, T payload) {
        return new EventEnvelope<>(
                UUID.randomUUID().toString(),
                eventType,
                tenantId,
                correlationId,
                Instant.now(),
                payload
        );
    }
}
