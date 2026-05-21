package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.SubscriptionUsageCheckRequest;
import com.unicorn.edumng.edumngsvc.dto.response.SubscriptionUsageCheckResponse;
import com.unicorn.edumng.edumngsvc.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 구독 사용량 컨트롤러
 *
 * <p>구독 플랜 한도 확인을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Subscription", description = "구독 관리 API")
@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    /**
     * 구독 사용량 한도 확인
     *
     * @param request 사용량 확인 요청
     * @return 사용 가능 여부 및 잔여 횟수
     */
    @Operation(summary = "구독 사용량 확인", description = "현재 구독 플랜의 기능 사용 한도를 확인한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/usage-check")
    public ApiResponse<SubscriptionUsageCheckResponse> checkUsage(
            @Valid @RequestBody SubscriptionUsageCheckRequest request) {
        log.info("구독 사용량 확인: instructorId={}, usageType={}", request.getInstructorId(), request.getUsageType());
        SubscriptionUsageCheckResponse response = subscriptionService.checkUsage(request);
        return ApiResponse.ok(response);
    }
}
