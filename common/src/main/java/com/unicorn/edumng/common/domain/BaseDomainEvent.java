package com.unicorn.edumng.common.domain;

import com.unicorn.edumng.common.dto.EventEnvelope;

import java.time.Instant;
import java.util.UUID;

public abstract class BaseDomainEvent {

    private final String eventId;
    private final String aggregateId;
    private final Instant occurredAt;
    private final String correlationId;

    protected BaseDomainEvent(String aggregateId, String correlationId) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredAt = Instant.now();
        this.correlationId = correlationId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public abstract String getEventType();

    public <T> EventEnvelope<T> toEnvelope(String tenantId, T payload) {
        return new EventEnvelope<>(eventId, getEventType(), tenantId, correlationId, occurredAt, payload);
    }
}
