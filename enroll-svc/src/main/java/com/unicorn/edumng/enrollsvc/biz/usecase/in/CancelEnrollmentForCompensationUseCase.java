package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.request.CompensateEnrollmentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.CompensateEnrollmentResponse;

/**
 * 환불 Saga 보상 — 신청 취소·정원 복원 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface CancelEnrollmentForCompensationUseCase {

    /**
     * 환불 Saga 보상 단계에서 신청을 취소하고 정원을 복원한다.
     *
     * <p>idempotencyKey 기반 멱등성 보장: 동일 키로 재호출 시 이전 결과 반환.</p>
     *
     * @param enrollmentId 신청 ID
     * @param request      보상 요청 (sagaId, idempotencyKey, 정원 복원 여부)
     * @return 보상 처리 결과
     */
    CompensateEnrollmentResponse cancelEnrollmentForCompensation(String enrollmentId,
                                                                   CompensateEnrollmentRequest request);
}
