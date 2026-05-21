package com.unicorn.edumng.edumngsvc.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Zoom 미팅 생성 요청 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@NoArgsConstructor
public class CreateZoomMeetingsRequest {

    @NotEmpty(message = "회차 ID 목록은 필수입니다.")
    private List<String> sessionIds;

    private Boolean sendReminder;
}
