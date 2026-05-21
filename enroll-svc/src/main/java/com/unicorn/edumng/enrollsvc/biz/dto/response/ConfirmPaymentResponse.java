package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 입금 확정 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class ConfirmPaymentResponse {

    private String matchId;
    private String enrollmentId;
    private String status;
    private boolean receiptQueued;
    private OffsetDateTime confirmedAt;
}
