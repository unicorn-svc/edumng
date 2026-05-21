package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 구독 사용량 확인 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class SubscriptionUsageCheckRequest {

    @NotBlank(message = "강사 ID는 필수입니다.")
    private String instructorId;

    @NotNull(message = "사용 유형은 필수입니다.")
    private String usageType;

    private Integer requestedAmount;
}
