package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 입금 매칭 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "payment_match", schema = "enroll_svc",
        indexes = {
                @Index(name = "idx_payment_match_course_status", columnList = "enrollment_id, status")
        })
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentMatchEntity extends BaseTimeEntity {

    @Id
    @Column(name = "match_id", length = 40)
    private String matchId;

    @Column(name = "enrollment_id", length = 40)
    private String enrollmentId;

    @Column(name = "transaction_id", length = 80, nullable = false)
    private String transactionId;

    @Column(name = "depositor_name", length = 80, nullable = false)
    private String depositorName;

    @Column(name = "amount", nullable = false)
    private int amount;

    @Column(name = "confidence", precision = 5, scale = 4, nullable = false)
    private BigDecimal confidence;

    @Column(name = "reason", columnDefinition = "text")
    private String reason;

    @Column(name = "reason_source", length = 20, nullable = false)
    private String reasonSource;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "confirmed_by", length = 40)
    private String confirmedBy;

    @Column(name = "confirmed_at")
    private OffsetDateTime confirmedAt;

    /**
     * 도메인 모델로 변환
     *
     * @return PaymentMatch 도메인
     */
    public PaymentMatch toDomain() {
        return PaymentMatch.builder()
                .matchId(matchId)
                .enrollmentId(enrollmentId)
                .transactionId(transactionId)
                .depositorName(depositorName)
                .amount(amount)
                .confidence(confidence)
                .reason(reason)
                .reasonSource(PaymentMatch.ReasonSource.valueOf(reasonSource))
                .status(PaymentMatch.MatchStatus.valueOf(status))
                .confirmedBy(confirmedBy)
                .confirmedAt(confirmedAt)
                .build();
    }

    /**
     * 도메인 모델로부터 엔티티 생성
     *
     * @param domain PaymentMatch 도메인
     * @return PaymentMatchEntity
     */
    public static PaymentMatchEntity fromDomain(PaymentMatch domain) {
        return PaymentMatchEntity.builder()
                .matchId(domain.getMatchId())
                .enrollmentId(domain.getEnrollmentId())
                .transactionId(domain.getTransactionId())
                .depositorName(domain.getDepositorName())
                .amount(domain.getAmount())
                .confidence(domain.getConfidence())
                .reason(domain.getReason())
                .reasonSource(domain.getReasonSource().name())
                .status(domain.getStatus().name())
                .confirmedBy(domain.getConfirmedBy())
                .confirmedAt(domain.getConfirmedAt())
                .build();
    }
}
