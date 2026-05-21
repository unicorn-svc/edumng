package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

/**
 * 수료 산정 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class CompletionCalculationResponse {

    private String calculationId;
    private int completedCount;
    private int borderlineCount;
    private String certificateJobId;
    private boolean discordRoleJobQueued;
}
