package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 환불 정책 도메인 모델
 *
 * <p>강좌 시작일과 신청 시각 기준으로 환불 가능 금액과 판정 근거를 계산한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class RefundPolicy {

    /** 강좌 시작일 */
    private OffsetDateTime courseStartsAt;

    /** 전액 환불 마감 기준 (강좌 시작 전 N일) */
    private int fullRefundDaysBeforeStart;

    /** 부분 환불 비율 (0.0 ~ 1.0) */
    private double partialRefundRatio;

    /**
     * 환불 가능 금액 계산
     *
     * <p>강좌 시작 전이면 전액 환불, 이후면 부분 환불 또는 0원.</p>
     *
     * @param paidAmount 결제 금액
     * @param requestedAt 환불 요청 시각
     * @return 환불 가능 금액
     */
    public int calculateRefundableAmount(int paidAmount, OffsetDateTime requestedAt) {
        if (requestedAt.isBefore(courseStartsAt)) {
            long daysBeforeStart = java.time.Duration.between(requestedAt, courseStartsAt).toDays();
            if (daysBeforeStart >= fullRefundDaysBeforeStart) {
                return paidAmount;
            }
            return (int) (paidAmount * partialRefundRatio);
        }
        return 0;
    }

    /**
     * 환불 정책 판정 근거 텍스트 생성
     *
     * @param requestedAt 환불 요청 시각
     * @return 판정 근거 텍스트
     */
    public String buildPolicyReason(OffsetDateTime requestedAt) {
        if (requestedAt.isBefore(courseStartsAt)) {
            long daysBeforeStart = java.time.Duration.between(requestedAt, courseStartsAt).toDays();
            if (daysBeforeStart >= fullRefundDaysBeforeStart) {
                return "강의 시작 전 청약철회 가능 기간 (" + daysBeforeStart + "일 전 요청)";
            }
            return "강의 시작 " + daysBeforeStart + "일 전 요청 — 부분 환불 적용";
        }
        return "강의 시작 후 환불 불가";
    }
}
