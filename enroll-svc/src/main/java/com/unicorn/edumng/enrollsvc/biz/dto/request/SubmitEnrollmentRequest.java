package com.unicorn.edumng.enrollsvc.biz.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 수강신청 접수 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class SubmitEnrollmentRequest {

    @NotBlank(message = "강좌 ID는 필수입니다")
    private String courseId;

    @NotBlank(message = "신청자명은 필수입니다")
    private String studentName;

    @NotBlank(message = "이메일은 필수입니다")
    @Email(message = "이메일 형식이 올바르지 않습니다")
    private String studentEmail;

    private String phone;

    @NotBlank(message = "입금자명은 필수입니다")
    private String depositorName;

    @NotNull(message = "동의 항목은 필수입니다")
    @Valid
    private AgreementsDto agreements;

    /**
     * 동의 항목 DTO
     */
    @Getter
    @NoArgsConstructor
    public static class AgreementsDto {

        @NotNull(message = "개인정보 수집·이용 동의는 필수입니다")
        private Boolean privacyRequired;

        @NotNull(message = "환불 정책 동의는 필수입니다")
        private Boolean refundPolicy;

        @NotNull(message = "라이브 녹화 동의는 필수입니다")
        private Boolean liveRecording;

        private Boolean marketing;
    }
}
