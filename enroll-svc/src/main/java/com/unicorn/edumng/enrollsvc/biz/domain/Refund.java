package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 환불·청약철회 도메인 모델
 *
 * <p>환불 요청과 정책 판정 결과를 표현한다.</p>
 * <p>상태 전이: ACCEPTED/REJECTED → COMPLETED</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class Refund {

    /** 환불 ID */
    private String refundId;

    /** 연결된 신청 ID */
    private String enrollmentId;

    /** 요청자 유형 */
    private RequesterType requesterType;

    /** 환불 사유 코드 */
    private String reasonCode;

    /** 환불 사유 상세 */
    private String reasonText;

    /** 환불 가능 금액 */
    private int refundableAmount;

    /** 정책 판정 근거 */
    private String policyReason;

    /** 환불 상태 */
    private RefundStatus status;

    /** 요청 시각 */
    private OffsetDateTime requestedAt;

    /** 완료 시각 */
    private OffsetDateTime completedAt;

    /**
     * 환불 요청자 유형
     */
    public enum RequesterType {
        STUDENT, INSTRUCTOR
    }

    /**
     * 환불 상태
     */
    public enum RefundStatus {
        ACCEPTED, REJECTED, COMPLETED
    }

    /**
     * 환불 완료 처리
     *
     * @return COMPLETED 상태의 Refund
     */
    public Refund complete() {
        return Refund.builder()
                .refundId(this.refundId)
                .enrollmentId(this.enrollmentId)
                .requesterType(this.requesterType)
                .reasonCode(this.reasonCode)
                .reasonText(this.reasonText)
                .refundableAmount(this.refundableAmount)
                .policyReason(this.policyReason)
                .status(RefundStatus.COMPLETED)
                .requestedAt(this.requestedAt)
                .completedAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 환불 승인 여부 확인
     */
    public boolean isAccepted() {
        return this.status == RefundStatus.ACCEPTED || this.status == RefundStatus.COMPLETED;
    }
}
