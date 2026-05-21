package com.unicorn.edumng.enrollsvc.biz.usecase.out;

import com.unicorn.edumng.common.domain.BaseDomainEvent;

/**
 * 도메인 이벤트 발행 아웃바운드 UseCase
 *
 * <p>Outbox 패턴: 비즈니스 트랜잭션 내에서 outbox에 저장하고,
 * 별도 스케줄러가 MSK로 relay한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
public interface EventPublisherGateway {

    /**
     * 도메인 이벤트를 Outbox에 저장한다.
     *
     * <p>실제 MSK 발행은 OutboxRelayScheduler가 처리한다.</p>
     *
     * @param event 발행할 도메인 이벤트
     */
    void publish(BaseDomainEvent event);
}
