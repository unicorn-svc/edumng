package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.OutboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/**
 * Outbox JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface OutboxJpaRepository extends JpaRepository<OutboxEntity, String> {

    /**
     * 발행 대기 중인 Outbox 메시지 조회 (배치 발행용)
     */
    @Query("SELECT o FROM OutboxEntity o WHERE o.status = 'READY' ORDER BY o.createdAt ASC")
    List<OutboxEntity> findReadyMessages();

    /**
     * 실패한 재시도 가능 메시지 조회
     */
    @Query("SELECT o FROM OutboxEntity o WHERE o.status = 'FAILED' AND o.retryCount < 3 ORDER BY o.createdAt ASC")
    List<OutboxEntity> findRetryableMessages();
}
