package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.NotificationRequestDto;
import com.unicorn.edumng.edumngsvc.dto.response.NotificationResponse;

/**
 * 알림 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface NotificationService {

    /**
     * 다채널 알림 발송 요청
     *
     * @param request 알림 발송 요청
     * @return 알림 발송 응답
     */
    NotificationResponse requestNotification(NotificationRequestDto request);
}
