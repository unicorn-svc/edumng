package com.unicorn.edumng.edumngsvc.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrollmentSummaryResponse {
    private String courseId;
    private int reservedCount;
    private int confirmedCount;
    private int waitlistCount;
    private int cancelledCount;
    private int unmatchedPaymentCount;
    private int conflictPaymentCount;
    private String lastUpdatedAt;
}
