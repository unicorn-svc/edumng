package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

/**
 * 강사 도메인 모델
 *
 * <p>온보딩 정보를 포함한 강사 집합체.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class Instructor {

    private String instructorId;
    private String email;
    private String instructorName;
    private String businessNo;
    private String taxType;
    private String industryCode;
    private String onboardingStatus;

    /** 계좌 자격증명 (JSON) */
    private String bankCredential;

    /** 약관 프로필 (JSON) */
    private String termsProfile;

    /** 강사 프로필 목록 (JSON) */
    private String instructorProfiles;

    /** 자격증명 연동 상태 (JSON) */
    private String credentialsStatus;

    /**
     * 온보딩 완료 여부
     */
    public boolean isOnboardingCompleted() {
        return "COMPLETED".equals(onboardingStatus);
    }
}
