package com.unicorn.edumng.enrollsvc.infra.gateway.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicorn.edumng.enrollsvc.infra.gateway.entity.OutboxEntity;
import com.unicorn.edumng.enrollsvc.infra.gateway.repository.OutboxJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Outbox Relay 스케줄러
 *
 * <p>주기적으로 outbox 테이블의 READY/FAILED(재시도 가능) 메시지를 MSK로 발행한다.
 * Kafka 발행 성공 시 PUBLISHED, 실패 시 FAILED로 상태를 변경한다.</p>
 *
 * @author 데브-백
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxJpaRepository outboxJpaRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topic.prefix:edumng.}")
    private String topicPrefix;

    /**
     * READY 메시지 발행 (5초마다)
     */
    @Scheduled(fixedDelayString = "${outbox.relay.fixed-delay-ms:5000}")
    @Transactional
    public void relayReadyMessages() {
        List<OutboxEntity> messages = outboxJpaRepository.findReadyMessages();
        if (messages.isEmpty()) {
            return;
        }
        log.debug("[OutboxRelayScheduler] READY 메시지 {}건 발행 시작", messages.size());
        relay(messages);
    }

    /**
     * FAILED(재시도 가능) 메시지 발행 (30초마다)
     */
    @Scheduled(fixedDelayString = "${outbox.relay.retry-delay-ms:30000}")
    @Transactional
    public void relayRetryableMessages() {
        List<OutboxEntity> messages = outboxJpaRepository.findRetryableMessages();
        if (messages.isEmpty()) {
            return;
        }
        log.info("[OutboxRelayScheduler] FAILED 재시도 메시지 {}건 발행 시작", messages.size());
        relay(messages);
    }

    // ── Private ──────────────────────────────────────────────────────────────

    private void relay(List<OutboxEntity> messages) {
        for (OutboxEntity outbox : messages) {
            String topic = topicPrefix + toTopicSuffix(outbox.getEventType());
            try {
                String payloadStr;
                try {
                    payloadStr = objectMapper.writeValueAsString(outbox.getPayloadJson());
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Outbox payload 직렬화 실패: " + outbox.getOutboxId(), e);
                }
                kafkaTemplate.send(topic, outbox.getAggregateId(), payloadStr)
                        .get(); // 동기 대기 (발행 보장)
                outbox.markPublished();
                outboxJpaRepository.save(outbox);
                log.debug("[OutboxRelayScheduler] 발행 완료. topic={}, aggregateId={}",
                        topic, outbox.getAggregateId());
            } catch (Exception e) {
                outbox.markFailed();
                outboxJpaRepository.save(outbox);
                log.error("[OutboxRelayScheduler] 발행 실패. topic={}, outboxId={}, retryCount={}",
                        topic, outbox.getOutboxId(), outbox.getRetryCount(), e);
            }
        }
    }

    /**
     * 이벤트 타입을 Kafka 토픽 접미사로 변환
     *
     * <p>예: "EnrollmentSubmitted" → "enrollment-submitted"</p>
     */
    private String toTopicSuffix(String eventType) {
        // CamelCase → kebab-case
        return eventType
                .replaceAll("([a-z])([A-Z])", "$1-$2")
                .toLowerCase();
    }
}
