package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 입금 매칭 목록 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class PaymentMatchListResponse {

    private List<PaymentMatchDto> items;

    /**
     * 입금 매칭 항목 DTO
     */
    @Getter
    @Builder
    public static class PaymentMatchDto {
        private String matchId;
        private String enrollmentId;
        private String studentName;
        private String depositorName;
        private int amount;
        private BigDecimal confidence;
        private String reason;
        private String status;
        private OffsetDateTime confirmedAt;
    }
}
