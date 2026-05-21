package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.response.InstructorSettingsResponse;
import com.unicorn.edumng.edumngsvc.service.InstructorSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Instructor", description = "강사 API")
@RestController
@RequestMapping("/api/v1/instructors")
@RequiredArgsConstructor
public class InstructorController {

    private final InstructorSettingsService instructorSettingsService;

    @Operation(summary = "강사 설정 조회", description = "강사 프로필·플랜·약관 등 마이페이지 설정 정보를 반환한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/{instructorId}/settings")
    public ApiResponse<InstructorSettingsResponse> getSettings(
            @Parameter(description = "강사 ID") @PathVariable String instructorId) {
        log.debug("강사 설정 조회: instructorId={}", instructorId);
        return ApiResponse.ok(instructorSettingsService.getSettings(instructorId));
    }
}
