package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 알림 발송 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class NotificationResponse {

    private String requestId;
    private String status;
}
