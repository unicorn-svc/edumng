package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 강사 온보딩 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class InstructorOnboardingRequest {

    @NotBlank(message = "이메일은 필수입니다.")
    @Email(message = "유효한 이메일 형식이 아닙니다.")
    private String email;

    @NotBlank(message = "강사명은 필수입니다.")
    private String instructorName;

    @NotBlank(message = "사업자번호는 필수입니다.")
    private String businessNo;

    @NotBlank(message = "과세 유형은 필수입니다.")
    private String taxType;

    private String industryCode;

    @NotNull(message = "계좌 자격증명은 필수입니다.")
    @Valid
    private BankCredentialDto bankCredential;

    private Boolean zoomOAuthConnected;
    private Boolean discordBotConnected;

    @NotNull(message = "약관 프로필은 필수입니다.")
    @Valid
    private TermsProfileDto termsProfile;

    private List<InstructorProfileDto> instructorProfiles;

    /** 계좌 자격증명 */
    @Getter
    @NoArgsConstructor
    public static class BankCredentialDto {
        private String connectionType;
        private String bankName;
        private String accountNoMasked;
        private String accountHolder;
    }

    /** 약관 프로필 */
    @Getter
    @NoArgsConstructor
    public static class TermsProfileDto {
        private String ecommerceBusinessNo;
        private String refundPolicyVersion;
        private Double earlyBirdRatio;
    }

    /** 강사 프로필 */
    @Getter
    @NoArgsConstructor
    public static class InstructorProfileDto {
        private String profileId;
        private String displayName;
        private String careerSummary;
        private List<String> certifications;
    }
}
