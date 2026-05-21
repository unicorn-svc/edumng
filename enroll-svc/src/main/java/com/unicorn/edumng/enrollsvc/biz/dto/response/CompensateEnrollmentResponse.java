package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 환불 Saga 보상 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CompensateEnrollmentResponse {

    private String enrollmentId;
    private String status;
    private boolean seatRestored;
    private String promotedEnrollmentId;
}
