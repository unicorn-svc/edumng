package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.CompletionCalculationRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CompletionCalculationResponse;

/**
 * 수료 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CompletionService {

    /**
     * 수료 기준 계산 및 수료증 발급 요청
     *
     * @param courseId 강좌 ID
     * @param request  수료 산정 요청
     * @return 수료 산정 응답
     */
    CompletionCalculationResponse calculateCompletion(String courseId, CompletionCalculationRequest request);
}
