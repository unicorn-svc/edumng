package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.response.CockpitSummaryResponse;
import com.unicorn.edumng.edumngsvc.service.CockpitService;
import com.unicorn.edumng.edumngsvc.service.CockpitActionService;
import com.unicorn.edumng.edumngsvc.dto.response.CockpitActionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 콕핏 컨트롤러
 *
 * <p>강사 콕핏 1뷰 요약 정보를 제공한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Cockpit", description = "강사 콕핏 API")
@RestController
@RequestMapping("/api/v1/cockpit")
@RequiredArgsConstructor
public class CockpitController {

    private final CockpitService cockpitService;
    private final CockpitActionService cockpitActionService;

    /**
     * 콕핏 요약 조회
     *
     * @param instructorId 강사 ID
     * @param courseId     강좌 ID (optional)
     * @return 콕핏 카드 목록
     */
    @Operation(summary = "콕핏 요약 조회", description = "강사 콕핏 1뷰 요약 정보를 카드 형태로 반환한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/summary")
    public ApiResponse<CockpitSummaryResponse> getSummary(
            @Parameter(description = "강사 ID") @RequestParam String instructorId,
            @Parameter(description = "강좌 ID (선택)") @RequestParam(required = false) String courseId) {
        log.debug("콕핏 요약 조회: instructorId={}, courseId={}", instructorId, courseId);
        CockpitSummaryResponse response = cockpitService.getSummary(instructorId, courseId);
        return ApiResponse.ok(response);
    }

    @Operation(summary = "오늘 처리할 액션 큐 조회",
            description = "강사가 오늘 처리해야 할 액션 목록(입금 대기·라이브 D-1·후기 응답 등)을 반환한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/actions")
    public ApiResponse<CockpitActionResponse> getActions(
            @Parameter(description = "강사 ID") @RequestParam String instructorId) {
        log.debug("콕핏 액션 큐 조회: instructorId={}", instructorId);
        return ApiResponse.ok(cockpitActionService.getActions(instructorId));
    }
}
