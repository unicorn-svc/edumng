package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * Saga 상태 응답 DTO
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class SagaStatusResponse {

    private String sagaId;
    private String status;
    private List<SagaStepDto> steps;

    /** Saga 단계 DTO */
    @Getter
    @Builder
    public static class SagaStepDto {
        private String stepName;
        private String status;
        private int retryCount;
    }
}
