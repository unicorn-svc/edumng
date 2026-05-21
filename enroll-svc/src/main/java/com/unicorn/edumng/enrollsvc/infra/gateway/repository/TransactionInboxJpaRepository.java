package com.unicorn.edumng.enrollsvc.infra.gateway.repository;

import com.unicorn.edumng.enrollsvc.infra.gateway.entity.TransactionInboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 거래내역 Inbox JPA 레포지토리
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface TransactionInboxJpaRepository extends JpaRepository<TransactionInboxEntity, String> {

    /**
     * Provider 거래 ID로 Inbox 조회 (멱등성 확인)
     */
    Optional<TransactionInboxEntity> findByProviderTransactionId(String providerTransactionId);
}
