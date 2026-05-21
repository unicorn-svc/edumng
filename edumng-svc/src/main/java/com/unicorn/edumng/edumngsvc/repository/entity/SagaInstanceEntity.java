package com.unicorn.edumng.edumngsvc.repository.entity;

import com.unicorn.edumng.common.entity.BaseTimeEntity;
import com.unicorn.edumng.edumngsvc.domain.SagaInstance;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.*;

/**
 * Saga 인스턴스 JPA 엔티티
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Entity
@Table(name = "saga_instance", schema = "edumng_svc")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaInstanceEntity extends BaseTimeEntity {

    @Id
    @Column(name = "saga_id", length = 40)
    private String sagaId;

    @Column(name = "saga_type", length = 40, nullable = false)
    private String sagaType;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "current_step", length = 80)
    private String currentStep;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "steps", columnDefinition = "jsonb")
    private String steps;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    /**
     * 도메인 객체로 변환
     */
    public SagaInstance toDomain() {
        return SagaInstance.builder()
                .sagaId(sagaId)
                .sagaType(sagaType)
                .status(status)
                .currentStep(currentStep)
                .steps(steps)
                .retryCount(retryCount)
                .build();
    }

    /**
     * 도메인 객체에서 엔티티 생성
     */
    public static SagaInstanceEntity fromDomain(SagaInstance domain) {
        return SagaInstanceEntity.builder()
                .sagaId(domain.getSagaId())
                .sagaType(domain.getSagaType())
                .status(domain.getStatus())
                .currentStep(domain.getCurrentStep())
                .steps(domain.getSteps())
                .retryCount(domain.getRetryCount())
                .build();
    }
}
