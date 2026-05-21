package com.unicorn.edumng.enrollsvc.biz.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 환불·청약철회 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class RefundRequest {

    @NotBlank(message = "신청 ID는 필수입니다")
    private String enrollmentId;

    @NotBlank(message = "요청자 유형은 필수입니다")
    private String requesterType;

    @NotBlank(message = "환불 사유 코드는 필수입니다")
    private String reasonCode;

    private String reasonText;
}
