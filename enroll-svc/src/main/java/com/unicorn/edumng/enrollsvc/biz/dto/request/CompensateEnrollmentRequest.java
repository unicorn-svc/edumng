package com.unicorn.edumng.enrollsvc.biz.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 환불 Saga 보상 — 신청 취소 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class CompensateEnrollmentRequest {

    @NotBlank(message = "Saga ID는 필수입니다")
    private String sagaId;

    @NotBlank(message = "멱등성 키는 필수입니다")
    private String idempotencyKey;

    private boolean restoreSeat = true;

    private boolean promoteWaitlist = true;
}
