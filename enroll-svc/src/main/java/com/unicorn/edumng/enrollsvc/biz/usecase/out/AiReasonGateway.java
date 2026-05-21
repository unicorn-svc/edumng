package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.enrollsvc.biz.domain.MatchReason;

/**
 * AI 매칭 근거 생성 아웃바운드 UseCase
 *
 * <p>ai-svc의 /api/v1/internal/infer/match를 호출하여 입금 매칭 근거를 생성한다.</p>
 * <p>Bulkhead: external-ai-svc 스레드풀, 타임아웃 500ms, 실패 시 룰 기반 폴백.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface AiReasonGateway {

    /**
     * ai-svc 호출로 입금 매칭 근거를 생성한다.
     *
     * <p>ai-svc 장애 또는 타임아웃 시 룰 기반 폴백 MatchReason을 반환한다.</p>
     *
     * @param depositorName    입금자명
     * @param enrollmentName   신청자명
     * @param amount           입금액
     * @param enrollmentAmount 신청 금액
     * @return 매칭 근거 (AI 또는 룰 기반)
     */
    MatchReason getMatchReason(String depositorName, String enrollmentName,
                                int amount, int enrollmentAmount);
}
