package com.unicorn.edumng.enrollsvc.biz.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 웹훅 접수 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class WebhookAcceptedResponse {

    private String inboxId;
    private boolean accepted;
}
