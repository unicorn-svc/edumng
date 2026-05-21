package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.CreateSubscriptionPaymentRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateSubscriptionPaymentResponse;
import com.unicorn.edumng.edumngsvc.service.SubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 구독 결제 컨트롤러
 *
 * <p>구독 플랜 결제 및 업그레이드를 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Subscription", description = "구독 관리 API")
@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
public class SubscriptionPaymentController {

    private final SubscriptionService subscriptionService;

    /**
     * 구독 결제 생성 (플랜 업그레이드)
     *
     * @param request 구독 결제 요청
     * @return 결제 결과 및 신규 구독 정보
     */
    @Operation(summary = "구독 결제", description = "구독 플랜을 결제하거나 업그레이드한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CreateSubscriptionPaymentResponse> createPayment(
            @Valid @RequestBody CreateSubscriptionPaymentRequest request) {
        log.info("구독 결제 요청: instructorId={}, targetPlan={}", request.getInstructorId(), request.getTargetPlan());
        CreateSubscriptionPaymentResponse response = subscriptionService.createPayment(request);
        return ApiResponse.ok(response);
    }
}
