package com.unicorn.edumng.edumngsvc.domain;

import lombok.Builder;
import lombok.Getter;

/**
 * Saga 인스턴스 도메인 모델
 *
 * <p>환불·보상 Saga의 실행 상태와 단계별 이력을 표현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Getter
@Builder
public class SagaInstance {

    private String sagaId;
    private String sagaType;

    /** Saga 상태: RUNNING / COMPLETED / FAILED */
    private String status;

    private String currentStep;

    /** 단계 이력 (JSON) */
    private String steps;

    private int retryCount;

    /**
     * Saga 실패 상태 전환
     */
    public SagaInstance fail() {
        return SagaInstance.builder()
                .sagaId(this.sagaId)
                .sagaType(this.sagaType)
                .status("FAILED")
                .currentStep(this.currentStep)
                .steps(this.steps)
                .retryCount(this.retryCount)
                .build();
    }

    /**
     * Saga 완료 상태 전환
     */
    public SagaInstance complete() {
        return SagaInstance.builder()
                .sagaId(this.sagaId)
                .sagaType(this.sagaType)
                .status("COMPLETED")
                .currentStep(this.currentStep)
                .steps(this.steps)
                .retryCount(this.retryCount)
                .build();
    }

    /**
     * 재시도 횟수 증가
     */
    public SagaInstance incrementRetry() {
        return SagaInstance.builder()
                .sagaId(this.sagaId)
                .sagaType(this.sagaType)
                .status("RUNNING")
                .currentStep(this.currentStep)
                .steps(this.steps)
                .retryCount(this.retryCount + 1)
                .build();
    }
}
