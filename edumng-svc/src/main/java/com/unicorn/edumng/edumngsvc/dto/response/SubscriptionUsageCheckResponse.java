package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 구독 사용량 확인 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class SubscriptionUsageCheckResponse {

    private boolean allowed;
    private String currentPlan;
    private int remaining;
    private boolean upgradeRequired;
}
