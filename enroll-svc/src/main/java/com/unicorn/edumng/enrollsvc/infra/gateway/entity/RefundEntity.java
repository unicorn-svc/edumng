package com.unicorn.edumng.enrollsvc.infra.gateway.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.enrollsvc.biz.domain.Refund;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 환불 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "refund", schema = "enroll_svc",
        indexes = {
                @Index(name = "idx_refund_enrollment", columnList = "enrollment_id")
        })
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundEntity extends BaseTimeEntity {

    @Id
    @Column(name = "refund_id", length = 40)
    private String refundId;

    @Column(name = "enrollment_id", length = 40, nullable = false)
    private String enrollmentId;

    @Column(name = "requester_type", length = 20, nullable = false)
    private String requesterType;

    @Column(name = "reason_code", length = 40, nullable = false)
    private String reasonCode;

    @Column(name = "reason_text", columnDefinition = "text")
    private String reasonText;

    @Column(name = "refundable_amount", nullable = false)
    private int refundableAmount;

    @Column(name = "policy_reason", columnDefinition = "text", nullable = false)
    private String policyReason;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "requested_at", nullable = false)
    private OffsetDateTime requestedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    /**
     * 도메인 모델로 변환
     */
    public Refund toDomain() {
        return Refund.builder()
                .refundId(refundId)
                .enrollmentId(enrollmentId)
                .requesterType(Refund.RequesterType.valueOf(requesterType))
                .reasonCode(reasonCode)
                .reasonText(reasonText)
                .refundableAmount(refundableAmount)
                .policyReason(policyReason)
                .status(Refund.RefundStatus.valueOf(status))
                .requestedAt(requestedAt)
                .completedAt(completedAt)
                .build();
    }

    /**
     * 도메인 모델로부터 엔티티 생성
     */
    public static RefundEntity fromDomain(Refund domain) {
        return RefundEntity.builder()
                .refundId(domain.getRefundId())
                .enrollmentId(domain.getEnrollmentId())
                .requesterType(domain.getRequesterType().name())
                .reasonCode(domain.getReasonCode())
                .reasonText(domain.getReasonText())
                .refundableAmount(domain.getRefundableAmount())
                .policyReason(domain.getPolicyReason())
                .status(domain.getStatus().name())
                .requestedAt(domain.getRequestedAt())
                .completedAt(domain.getCompletedAt())
                .build();
    }
}
