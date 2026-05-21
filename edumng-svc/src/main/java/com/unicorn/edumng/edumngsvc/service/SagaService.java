package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.RetrySagaRequest;
import com.unicorn.edumng.edumngsvc.dto.response.RetrySagaResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SagaStatusResponse;

/**
 * Saga 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface SagaService {

    /**
     * Saga 상태 조회
     *
     * @param sagaId Saga ID
     * @return Saga 상태 응답
     */
    SagaStatusResponse getStatus(String sagaId);

    /**
     * 실패한 Saga 보상 단계 재시도
     *
     * @param sagaId  Saga ID
     * @param request 재시도 요청
     * @return 재시도 응답
     */
    RetrySagaResponse retry(String sagaId, RetrySagaRequest request);
}
