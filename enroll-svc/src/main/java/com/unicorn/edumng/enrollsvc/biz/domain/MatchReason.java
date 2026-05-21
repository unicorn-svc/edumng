package com.unicorn.edumng.enrollsvc.biz.domain;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * 입금 매칭 근거 도메인 모델
 *
 * <p>AI 또는 룰 기반으로 생성된 매칭 근거를 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class MatchReason {

    /** 매칭 신뢰도 (0.0 ~ 1.0) */
    private BigDecimal confidence;

    /** 근거 텍스트 (1줄) */
    private String reason;

    /** 근거 출처 */
    private PaymentMatch.ReasonSource source;

    /**
     * 룰 기반 폴백 근거 생성
     *
     * <p>ai-svc 타임아웃 또는 장애 시 사용된다.</p>
     *
     * @param depositorName 입금자명
     * @param enrollmentName 신청자명
     * @param amount 입금액
     * @param enrollmentAmount 신청 금액
     * @return 룰 기반 MatchReason
     */
    public static MatchReason ruleBasedFallback(String depositorName, String enrollmentName,
                                                 int amount, int enrollmentAmount) {
        boolean nameMatch = depositorName != null && depositorName.equals(enrollmentName);
        boolean amountMatch = amount == enrollmentAmount;

        BigDecimal confidence;
        String reason;

        if (nameMatch && amountMatch) {
            confidence = new BigDecimal("0.90");
            reason = "신청자명과 입금자명, 금액이 모두 일치함 (룰 기반)";
        } else if (amountMatch) {
            confidence = new BigDecimal("0.60");
            reason = "금액은 일치하나 입금자명이 다름 (룰 기반)";
        } else if (nameMatch) {
            confidence = new BigDecimal("0.50");
            reason = "입금자명은 일치하나 금액이 다름 (룰 기반)";
        } else {
            confidence = new BigDecimal("0.20");
            reason = "입금자명과 금액 모두 불일치 (룰 기반)";
        }

        return MatchReason.builder()
                .confidence(confidence)
                .reason(reason)
                .source(PaymentMatch.ReasonSource.RULE)
                .build();
    }
}
