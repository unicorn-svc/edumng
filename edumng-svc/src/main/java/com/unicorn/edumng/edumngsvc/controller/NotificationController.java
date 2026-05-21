package com.unicorn.edumng.edumngsvc.controller;

import com.unicorn.edumng.common.dto.ApiResponse;
import com.unicorn.edumng.edumngsvc.dto.request.NotificationRequestDto;
import com.unicorn.edumng.edumngsvc.dto.response.NotificationResponse;
import com.unicorn.edumng.edumngsvc.service.NotificationService;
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
 * 알림 컨트롤러
 *
 * <p>다채널 알림 발송 요청을 처리한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Tag(name = "Notification", description = "알림 발송 API")
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 알림 발송 요청
     *
     * @param request 알림 발송 요청
     * @return 발송 요청 접수 결과
     */
    @Operation(summary = "알림 발송 요청", description = "이메일/SMS/알림톡/Discord 등 다채널 알림 발송을 요청한다.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<NotificationResponse> requestNotification(
            @Valid @RequestBody NotificationRequestDto request) {
        log.info("알림 발송 요청: instructorId={}, template={}", request.getInstructorId(), request.getTemplateKey());
        NotificationResponse response = notificationService.requestNotification(request);
        return ApiResponse.ok(response);
    }
}
