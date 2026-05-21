package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.request.ConfirmPaymentRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.ConfirmPaymentResponse;

/**
 * 입금 매칭 확정 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface ConfirmPaymentMatchUseCase {

    /**
     * 강사 1클릭으로 입금 매칭을 확정하고 PaymentConfirmed 이벤트를 발행한다.
     *
     * @param matchId 매칭 후보 ID
     * @param request 확정 요청 (강사 ID, 멱등성 키)
     * @return 확정 결과
     */
    ConfirmPaymentResponse confirmPaymentMatch(String matchId, ConfirmPaymentRequest request);
}
