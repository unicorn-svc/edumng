package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 환불 접수 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class RefundResponse {

    private String refundId;
    private String status;
    private int refundableAmount;
    private String policyReason;
}
