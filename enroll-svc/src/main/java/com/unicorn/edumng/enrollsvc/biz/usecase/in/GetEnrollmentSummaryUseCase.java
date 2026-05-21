package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.response.EnrollmentSummaryResponse;

/**
 * 콕핏용 신청 요약 조회 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface GetEnrollmentSummaryUseCase {

    /**
     * 강좌별 신청·입금·확정 요약을 조회한다.
     *
     * <p>CQRS Read Model 기반 조회 — Outbox 이벤트 갱신 SLA 60초.</p>
     *
     * @param courseId 강좌 ID
     * @return 신청 요약
     */
    EnrollmentSummaryResponse getEnrollmentSummary(String courseId);
}
