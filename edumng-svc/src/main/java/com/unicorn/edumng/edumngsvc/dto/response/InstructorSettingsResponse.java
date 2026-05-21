package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.Map;

/**
 * 강사 설정 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class InstructorSettingsResponse {

    private String instructorId;
    private String name;
    private String nickname;
    private String email;
    private String planName;
    private String planExpiry;
    private double earlyBirdRatio;
    private List<Map<String, Object>> profiles;
    private List<Object> termsVersions;
    private double aiUsageKrw;
    private double aiLimitKrw;
    private String referralCode;
    private int referralCount;
    private double referralRewardKrw;
    private String businessName;
    private String representative;
    private String businessRegNo;
    private String ecommerceRegNo;
    private String address;
    private String contactPhone;
    private String contactEmail;
}
