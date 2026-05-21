package com.unicorn.edumng.enrollsvc.biz.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 입금 매칭 확정 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class ConfirmPaymentRequest {

    @NotBlank(message = "강사 ID는 필수입니다")
    private String instructorId;

    @NotBlank(message = "멱등성 키는 필수입니다")
    private String idempotencyKey;

    private String memo;
}
