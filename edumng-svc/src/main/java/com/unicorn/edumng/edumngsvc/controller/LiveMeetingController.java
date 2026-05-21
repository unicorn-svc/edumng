package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.CreateZoomMeetingsRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateZoomMeetingsResponse;
import com.unicorn.edumng.edumngsvc.service.LiveMeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 라이브 미팅 컨트롤러
 *
 * <p>Zoom 라이브 미팅 생성을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "LiveMeeting", description = "Zoom 라이브 미팅 관리 API")
@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
public class LiveMeetingController {

    private final LiveMeetingService liveMeetingService;

    /**
     * 강좌 Zoom 미팅 일괄 생성
     *
     * @param courseId 강좌 ID
     * @param request  미팅 생성 요청
     * @return 생성된 미팅 목록
     */
    @Operation(summary = "Zoom 미팅 생성", description = "강좌의 회차별 Zoom 미팅을 일괄 생성한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping("/{courseId}/zoom-meetings")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CreateZoomMeetingsResponse> createZoomMeetings(
            @Parameter(description = "강좌 ID") @PathVariable String courseId,
            @Valid @RequestBody CreateZoomMeetingsRequest request) {
        log.info("Zoom 미팅 생성 요청: courseId={}", courseId);
        CreateZoomMeetingsResponse response = liveMeetingService.createZoomMeetings(courseId, request);
        return ApiResponse.ok(response);
    }
}
