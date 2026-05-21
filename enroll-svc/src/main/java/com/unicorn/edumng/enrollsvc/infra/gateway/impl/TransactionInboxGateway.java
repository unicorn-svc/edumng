package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.TransactionInbox;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.TransactionInboxWriter;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.TransactionInboxEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.TransactionInboxJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 거래내역 Inbox Gateway 구현체
 *
 * <p>TransactionInboxWriter 아웃바운드 포트를 JPA로 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Component
@RequiredArgsConstructor
public class TransactionInboxGateway implements TransactionInboxWriter {

    private final TransactionInboxJpaRepository transactionInboxJpaRepository;

    @Override
    public TransactionInbox save(TransactionInbox inbox) {
        TransactionInboxEntity entity = TransactionInboxEntity.fromDomain(inbox);
        return transactionInboxJpaRepository.save(entity).toDomain();
    }

    @Override
    public Optional<TransactionInbox> findByProviderTransactionId(String providerTransactionId) {
        return transactionInboxJpaRepository.findByProviderTransactionId(providerTransactionId)
                .map(TransactionInboxEntity::toDomain);
    }
}
