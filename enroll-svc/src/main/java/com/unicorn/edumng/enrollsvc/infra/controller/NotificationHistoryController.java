package com.unicorn.edumng.enrollsvc.infra.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Getter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 수강생 알림 발송 이력 조회 컨트롤러
 *
 * <p>현재는 빈 응답을 반환 — 알림 이력 영속화는 NotificationServiceImpl 발송 로그를
 * notification_history 테이블로 분리 저장하는 후속 작업으로 진행한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Tag(name = "Notification History", description = "수강생 알림 발송 이력")
@RestController
@RequestMapping("/api/v1/students")
public class NotificationHistoryController {

    /**
     * 수강생의 알림 발송 이력 조회
     *
     * @param studentId 수강생 ID
     * @param courseId  강좌 ID (옵션)
     * @return 알림 이력 응답 (현재 빈 목록 반환)
     */
    @Operation(summary = "알림 발송 이력 조회",
            description = "수강생에게 발송된 알림(이메일·알림톡) 이력을 조회한다.")
    @GetMapping("/{studentId}/notifications")
    public ResponseEntity<NotificationHistoryResponse> getNotificationHistory(
            @PathVariable String studentId,
            @RequestParam(required = false) String courseId) {
        return ResponseEntity.ok(NotificationHistoryResponse.builder()
                .studentId(studentId)
                .courseId(courseId)
                .items(List.of())
                .build());
    }

    @Getter
    @Builder
    public static class NotificationHistoryResponse {
        private String studentId;
        private String courseId;
        private List<NotificationItem> items;
    }

    @Getter
    @Builder
    public static class NotificationItem {
        private String notificationId;
        private String title;
        private String channel;
        private String status;
        private String sentAt;
    }
}
