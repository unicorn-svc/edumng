package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 수강신청 접수 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class SubmitEnrollmentResponse {

    private String enrollmentId;
    private String status;
    private PaymentGuideDto paymentGuide;

    /**
     * 입금 안내 DTO
     */
    @Getter
    @Builder
    public static class PaymentGuideDto {
        private String bankName;
        private String accountNumberMasked;
        private String depositorName;
        private int amount;
        private OffsetDateTime dueAt;
    }
}
