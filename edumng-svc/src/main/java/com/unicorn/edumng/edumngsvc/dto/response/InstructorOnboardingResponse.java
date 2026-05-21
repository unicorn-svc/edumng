package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 강사 온보딩 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class InstructorOnboardingResponse {

    private String instructorId;
    private boolean trialActivated;
    private String onboardingStatus;
    private List<String> checklist;
}
