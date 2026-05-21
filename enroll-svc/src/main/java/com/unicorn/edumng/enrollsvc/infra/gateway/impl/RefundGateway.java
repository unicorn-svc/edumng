package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.unicorn.edumng.enrollsvc.biz.domain.Refund;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.RefundWriter;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.RefundEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.RefundJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 환불 Gateway 구현체
 *
 * <p>RefundWriter 아웃바운드 포트를 JPA로 구현한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Component
@RequiredArgsConstructor
public class RefundGateway implements RefundWriter {

    private final RefundJpaRepository refundJpaRepository;

    @Override
    public Refund save(Refund refund) {
        RefundEntity entity = RefundEntity.fromDomain(refund);
        return refundJpaRepository.save(entity).toDomain();
    }

    @Override
    public Optional<Refund> findLatestByEnrollmentId(String enrollmentId) {
        return refundJpaRepository.findLatestByEnrollmentId(enrollmentId)
                .map(RefundEntity::toDomain);
    }
}
