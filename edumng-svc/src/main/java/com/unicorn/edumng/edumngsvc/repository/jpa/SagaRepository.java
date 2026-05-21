package com.unicorn.edumng.edumngsvc.repository.jpa;

import com.unicorn.edumng.edumngsvc.repository.entity.SagaInstanceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Saga 인스턴스 JPA 리포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface SagaRepository extends JpaRepository<SagaInstanceEntity, String> {

    /**
     * 상태별 Saga 목록 조회
     */
    List<SagaInstanceEntity> findByStatus(String status);
}
