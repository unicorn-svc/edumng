package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 구독 결제 생성 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CreateSubscriptionPaymentResponse {

    private String subscriptionId;
    private String plan;
    private String status;
    private OffsetDateTime nextBillingAt;
}
