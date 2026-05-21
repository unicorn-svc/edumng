package com.unicorn.edumng.edumngsvc.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * Zoom 출결 웹훅 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class ZoomAttendanceWebhookRequest {

    private String eventId;
    private String meetingId;
    private String participantEmail;
    private OffsetDateTime joinedAt;
    private OffsetDateTime leftAt;
}
