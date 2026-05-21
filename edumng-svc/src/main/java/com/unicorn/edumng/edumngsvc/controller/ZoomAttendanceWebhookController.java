package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.ZoomAttendanceWebhookRequest;
import com.unicorn.edumng.edumngsvc.dto.response.WebhookAcceptedResponse;
import com.unicorn.edumng.edumngsvc.service.LiveMeetingService;
import io.swagger.v3.oas.annotations.Operation;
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
 * Zoom 출석 웹훅 컨트롤러
 *
 * <p>Zoom에서 발송하는 출석 이벤트를 수신하여 처리한다.
 * 웹훅 엔드포인트는 JWT 인증 없이 접근 가능하다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Webhook", description = "외부 서비스 웹훅 수신 API")
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class ZoomAttendanceWebhookController {

    private final LiveMeetingService liveMeetingService;

    /**
     * Zoom 출석 이벤트 수신
     *
     * @param request Zoom 출석 웹훅 페이로드
     * @return 웹훅 수신 확인
     */
    @Operation(summary = "Zoom 출석 웹훅", description = "Zoom에서 발송하는 출석 이벤트를 수신한다. JWT 인증 불필요.")
    @PostMapping("/zoom/attendance")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<WebhookAcceptedResponse> receiveZoomAttendance(
            @Valid @RequestBody ZoomAttendanceWebhookRequest request) {
        log.info("Zoom 출석 웹훅 수신: meetingId={}, email={}", request.getMeetingId(), request.getParticipantEmail());
        WebhookAcceptedResponse response = liveMeetingService.handleAttendanceWebhook(request);
        return ApiResponse.ok(response);
    }
}
