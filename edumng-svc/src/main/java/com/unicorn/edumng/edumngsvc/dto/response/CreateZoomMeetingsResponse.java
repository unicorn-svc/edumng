package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * Zoom 미팅 생성 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CreateZoomMeetingsResponse {

    private String jobId;
    private String status;
    private int expectedCompletionSeconds;
}
