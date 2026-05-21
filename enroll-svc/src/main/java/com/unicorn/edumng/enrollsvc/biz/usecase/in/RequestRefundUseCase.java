package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.request.RefundRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.RefundResponse;

/**
 * 환불·청약철회 요청 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface RequestRefundUseCase {

    /**
     * 환불·청약철회 요청을 접수하고 RefundRequested 이벤트를 발행한다.
     *
     * @param request 환불 요청
     * @return 환불 접수 결과
     */
    RefundResponse requestRefund(RefundRequest request);
}
