package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.CreateSubscriptionPaymentRequest;
import com.unicorn.edumng.edumngsvc.dto.request.SubscriptionUsageCheckRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateSubscriptionPaymentResponse;
import com.unicorn.edumng.edumngsvc.dto.response.SubscriptionUsageCheckResponse;

/**
 * 구독 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface SubscriptionService {

    /**
     * 구독 사용량 한도 확인
     *
     * @param request 사용량 확인 요청
     * @return 사용 가능 여부 응답
     */
    SubscriptionUsageCheckResponse checkUsage(SubscriptionUsageCheckRequest request);

    /**
     * 구독 결제 생성
     *
     * @param request 구독 결제 요청
     * @return 구독 결제 응답
     */
    CreateSubscriptionPaymentResponse createPayment(CreateSubscriptionPaymentRequest request);
}
