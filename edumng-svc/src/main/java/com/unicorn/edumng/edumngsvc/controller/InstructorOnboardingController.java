package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.InstructorOnboardingRequest;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorOnboardingResponse;
import com.unicorn.edumng.edumngsvc.service.OnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 강사 온보딩 컨트롤러
 *
 * <p>신규 강사 등록 및 초기 설정을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Onboarding", description = "강사 온보딩 API")
@RestController
@RequestMapping("/api/v1/onboarding")
@RequiredArgsConstructor
public class InstructorOnboardingController {

    private final OnboardingService onboardingService;

    /**
     * 강사 온보딩 등록
     *
     * @param request 강사 정보 요청
     * @return 온보딩 결과 (체크리스트 포함)
     */
    @Operation(summary = "강사 온보딩", description = "신규 강사를 등록하고 초기 설정을 완료한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/instructors")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InstructorOnboardingResponse> onboardInstructor(
            @Valid @RequestBody InstructorOnboardingRequest request) {
        log.info("강사 온보딩 요청: email={}", request.getEmail());
        InstructorOnboardingResponse response = onboardingService.saveOnboarding(request);
        return ApiResponse.ok(response);
    }
}
