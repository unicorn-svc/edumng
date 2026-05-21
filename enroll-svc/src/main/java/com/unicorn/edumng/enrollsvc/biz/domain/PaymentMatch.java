package com.unicorn.edumng.enrollsvc.biz.domain;

import com.unicorn.edumng.common.exception.BusinessException;
import com.unicorn.edumng.common.exception.ErrorCode;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 입금 매칭 도메인 모델
 *
 * <p>거래내역과 수강신청 간 매칭 후보를 표현한다.</p>
 * <p>상태 전이: MATCHED/CONFLICT → CONFIRMED</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class PaymentMatch {

    /** 매칭 후보 ID */
    private String matchId;

    /** 연결된 신청 ID */
    private String enrollmentId;

    /** 거래내역 Provider ID */
    private String transactionId;

    /** 실제 입금자명 */
    private String depositorName;

    /** 실제 입금 금액 */
    private int amount;

    /** 매칭 신뢰도 (0.0 ~ 1.0) */
    private BigDecimal confidence;

    /** 매칭 근거 텍스트 */
    private String reason;

    /** 근거 출처 */
    private ReasonSource reasonSource;

    /** 매칭 상태 */
    private MatchStatus status;

    /** 확정한 강사 ID */
    private String confirmedBy;

    /** 확정 시각 */
    private OffsetDateTime confirmedAt;

    /**
     * 매칭 근거 출처
     */
    public enum ReasonSource {
        RULE, LLM, CACHE
    }

    /**
     * 매칭 상태
     */
    public enum MatchStatus {
        MATCHED, CONFLICT, CONFIRMED
    }

    /**
     * 강사 1클릭 확정
     *
     * <p>MATCHED 또는 CONFLICT 상태에서만 확정 가능하다.</p>
     *
     * @param instructorId 확정 강사 ID
     * @return CONFIRMED 상태의 PaymentMatch
     * @throws BusinessException 이미 확정된 경우
     */
    public PaymentMatch confirm(String instructorId) {
        if (this.status == MatchStatus.CONFIRMED) {
            throw new BusinessException(ErrorCode.CONFLICT, "이미 확정된 매칭 후보입니다.");
        }
        return PaymentMatch.builder()
                .matchId(this.matchId)
                .enrollmentId(this.enrollmentId)
                .transactionId(this.transactionId)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .confidence(this.confidence)
                .reason(this.reason)
                .reasonSource(this.reasonSource)
                .status(MatchStatus.CONFIRMED)
                .confirmedBy(instructorId)
                .confirmedAt(OffsetDateTime.now())
                .build();
    }

    /**
     * 동명이인 충돌 상태로 전환
     *
     * @return CONFLICT 상태의 PaymentMatch
     */
    public PaymentMatch markConflict() {
        return PaymentMatch.builder()
                .matchId(this.matchId)
                .enrollmentId(this.enrollmentId)
                .transactionId(this.transactionId)
                .depositorName(this.depositorName)
                .amount(this.amount)
                .confidence(this.confidence)
                .reason(this.reason)
                .reasonSource(this.reasonSource)
                .status(MatchStatus.CONFLICT)
                .confirmedBy(this.confirmedBy)
                .confirmedAt(this.confirmedAt)
                .build();
    }
}
