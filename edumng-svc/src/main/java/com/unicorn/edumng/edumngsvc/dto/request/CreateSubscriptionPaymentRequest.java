package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 구독 결제 생성 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class CreateSubscriptionPaymentRequest {

    @NotBlank(message = "강사 ID는 필수입니다.")
    private String instructorId;

    @NotBlank(message = "대상 플랜은 필수입니다.")
    private String targetPlan;

    @NotBlank(message = "결제 수단 ID는 필수입니다.")
    private String paymentMethodId;

    private String referralCode;
}
