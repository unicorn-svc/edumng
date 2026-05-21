package com.unicorn.edumng.enrollsvc.biz.usecase.in;

import com.unicorn.edumng.enrollsvc.biz.dto.request.TransactionWebhookRequest;
import com.unicorn.edumng.enrollsvc.biz.dto.response.WebhookAcceptedResponse;

/**
 * 거래내역 웹훅 수신 UseCase (인바운드)
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface ReceiveTransactionWebhookUseCase {

    /**
     * 거래내역 Gateway 웹훅을 수신하여 Inbox에 저장하고 매칭을 시도한다.
     *
     * <p>서명 검증 실패 시 UnauthorizedException 발생.</p>
     * <p>provider_transaction_id 중복 시 멱등성 처리 (202 반환).</p>
     *
     * @param request   웹훅 요청 본문
     * @param signature X-Webhook-Signature 헤더 값
     * @return 웹훅 접수 결과
     */
    WebhookAcceptedResponse receiveTransactionWebhook(TransactionWebhookRequest request, String signature);
}
