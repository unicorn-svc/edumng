package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Map;

/**
 * Outbox JPA 엔티티
 *
 * <p>도메인 이벤트를 트랜잭션 내에서 안전하게 저장하고 별도 스케줄러가 MSK로 relay한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "outbox", schema = "enroll_svc",
        indexes = {
                @Index(name = "idx_outbox_status", columnList = "status, created_at")
        })
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEntity {

    @Id
    @Column(name = "outbox_id", length = 40)
    private String outboxId;

    @Column(name = "event_type", length = 80, nullable = false)
    private String eventType;

    @Column(name = "aggregate_id", length = 80, nullable = false)
    private String aggregateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> payloadJson;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "correlation_id", length = 80, nullable = false)
    private String correlationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    /**
     * 발행 완료 처리
     */
    public void markPublished() {
        this.status = "PUBLISHED";
        this.publishedAt = Instant.now();
    }

    /**
     * 발행 실패 처리
     */
    public void markFailed() {
        this.status = "FAILED";
        this.retryCount = this.retryCount + 1;
    }
}
