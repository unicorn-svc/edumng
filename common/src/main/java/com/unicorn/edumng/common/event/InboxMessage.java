package com.unicorn.edumng.common.event;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "inbox_message")
public class InboxMessage extends BaseTimeEntity {

    @Id
    @Column(name = "inbox_id", nullable = false, updatable = false)
    private String inboxId;

    @Column(name = "source", nullable = false)
    private String source;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private String idempotencyKey;

    @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "processed", nullable = false)
    private boolean processed;

    protected InboxMessage() {}

    public InboxMessage(String source, String idempotencyKey, String payloadJson) {
        this.inboxId = UUID.randomUUID().toString();
        this.source = source;
        this.idempotencyKey = idempotencyKey;
        this.payloadJson = payloadJson;
        this.processed = false;
    }

    public String getInboxId() { return inboxId; }
    public String getSource() { return source; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getPayloadJson() { return payloadJson; }
    public boolean isProcessed() { return processed; }

    public void markProcessed() { this.processed = true; }
}
