package com.unicorn.edumng.common.event;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "outbox_message")
public class OutboxMessage extends BaseTimeEntity {

    @Id
    @Column(name = "outbox_id", nullable = false, updatable = false)
    private String outboxId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    protected OutboxMessage() {}

    public OutboxMessage(String eventType, String payloadJson) {
        this.outboxId = UUID.randomUUID().toString();
        this.eventType = eventType;
        this.payloadJson = payloadJson;
        this.status = "PENDING";
        this.retryCount = 0;
    }

    public String getOutboxId() { return outboxId; }
    public String getEventType() { return eventType; }
    public String getPayloadJson() { return payloadJson; }
    public String getStatus() { return status; }
    public int getRetryCount() { return retryCount; }

    public void markSent() { this.status = "SENT"; }
    public void markFailed() { this.status = "FAILED"; }
    public void incrementRetry() { this.retryCount++; }
}
