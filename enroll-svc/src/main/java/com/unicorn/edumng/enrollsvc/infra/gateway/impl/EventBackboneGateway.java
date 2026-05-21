package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.common.domain.BaseDomainEvent;
import com.unicorn.edumng.enrollsvc.biz.usecase.out.EventPublisherGateway;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.OutboxEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.OutboxJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Outbox 기반 이벤트 발행 Gateway 구현체
 *
 * <p>비즈니스 트랜잭션 내에서 outbox 테이블에 이벤트를 저장한다.
 * 실제 MSK 발행은 {@link OutboxRelayScheduler}가 담당한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventBackboneGateway implements EventPublisherGateway {

    private final OutboxJpaRepository outboxJpaRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(BaseDomainEvent event) {
        Map<String, Object> payloadMap;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> converted = objectMapper.convertValue(event, Map.class);
            payloadMap = converted;
        } catch (Exception e) {
            log.error("[EventBackboneGateway] 이벤트 직렬화 실패. eventType={}", event.getEventType(), e);
            throw new IllegalStateException("이벤트 직렬화 실패: " + event.getEventType(), e);
        }

        String correlationId = (event.getCorrelationId() != null)
                ? event.getCorrelationId()
                : UUID.randomUUID().toString();

        OutboxEntity outbox = OutboxEntity.builder()
                .outboxId(UUID.randomUUID().toString())
                .eventType(event.getEventType())
                .aggregateId(event.getAggregateId())
                .payloadJson(payloadMap)
                .status("READY")
                .retryCount(0)
                .correlationId(correlationId)
                .createdAt(Instant.now())
                .build();

        outboxJpaRepository.save(outbox);
        log.debug("[EventBackboneGateway] Outbox 저장 완료. eventType={}, aggregateId={}",
                event.getEventType(), event.getAggregateId());
    }
}
