package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

/**
 * 신청 요약 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class EnrollmentSummaryResponse {

    private String courseId;
    private int reservedCount;
    private int confirmedCount;
    private int waitlistCount;
    private int cancelledCount;
    private int unmatchedPaymentCount;
    private int conflictPaymentCount;
    private OffsetDateTime lastUpdatedAt;
}
