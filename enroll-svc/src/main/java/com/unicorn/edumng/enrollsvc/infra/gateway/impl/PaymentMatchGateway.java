package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.PaymentMatch;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.PaymentMatchReader;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.PaymentMatchWriter;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.PaymentMatchEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.PaymentMatchJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 입금 매칭 Gateway 구현체
 *
 * <p>PaymentMatchReader + PaymentMatchWriter 아웃바운드 포트를 JPA로 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Component
@RequiredArgsConstructor
public class PaymentMatchGateway implements PaymentMatchReader, PaymentMatchWriter {

    private final PaymentMatchJpaRepository paymentMatchJpaRepository;

    @Override
    public Optional<PaymentMatch> findById(String matchId) {
        return paymentMatchJpaRepository.findById(matchId)
                .map(PaymentMatchEntity::toDomain);
    }

    @Override
    public List<PaymentMatch> findByCourseId(String courseId, String status) {
        List<PaymentMatchEntity> entities = (status == null)
                ? paymentMatchJpaRepository.findByCourseId(courseId)
                : paymentMatchJpaRepository.findByCourseIdAndStatus(courseId, status);
        return entities.stream()
                .map(PaymentMatchEntity::toDomain)
                .toList();
    }

    @Override
    public boolean existsByTransactionId(String transactionId) {
        return paymentMatchJpaRepository.existsByTransactionId(transactionId);
    }

    @Override
    public PaymentMatch save(PaymentMatch paymentMatch) {
        PaymentMatchEntity entity = PaymentMatchEntity.fromDomain(paymentMatch);
        return paymentMatchJpaRepository.save(entity).toDomain();
    }
}
