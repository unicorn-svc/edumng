package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.CreateZoomMeetingsRequest;
import com.unicorn.edumng.edumngsvc.dto.request.ZoomAttendanceWebhookRequest;
import com.unicorn.edumng.edumngsvc.dto.response.CreateZoomMeetingsResponse;
import com.unicorn.edumng.edumngsvc.dto.response.WebhookAcceptedResponse;

/**
 * 라이브 미팅 서비스 인터페이스
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface LiveMeetingService {

    /**
     * 회차별 Zoom 미팅 생성
     *
     * @param courseId 강좌 ID
     * @param request  Zoom 미팅 생성 요청
     * @return Zoom 미팅 생성 응답
     */
    CreateZoomMeetingsResponse createZoomMeetings(String courseId, CreateZoomMeetingsRequest request);

    /**
     * Zoom 출결 웹훅 처리
     *
     * @param request 웹훅 요청
     * @return 웹훅 접수 응답
     */
    WebhookAcceptedResponse handleAttendanceWebhook(ZoomAttendanceWebhookRequest request);
}
