package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.response.CockpitSummaryResponse;

/**
 * 콕핏 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CockpitService {

    /**
     * 강사 콕핏 1뷰 요약 조회
     *
     * <p>Bulkhead + stale cache 폴백으로 P95 1.5초 보장.</p>
     *
     * @param instructorId 강사 ID
     * @param courseId     강좌 ID (선택)
     * @return 콕핏 요약 응답
     */
    CockpitSummaryResponse getSummary(String instructorId, String courseId);
}
