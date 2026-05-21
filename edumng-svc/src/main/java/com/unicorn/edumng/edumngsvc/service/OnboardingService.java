package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.InstructorOnboardingRequest;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorOnboardingResponse;

/**
 * 강사 온보딩 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface OnboardingService {

    /**
     * 강사 온보딩 정보 저장
     *
     * @param request 온보딩 요청
     * @return 온보딩 응답
     */
    InstructorOnboardingResponse saveOnboarding(InstructorOnboardingRequest request);
}
