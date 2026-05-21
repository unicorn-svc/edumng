package com.unicorn.edumng.common.event;

import com.unicorn.edumng.common.domain.BaseDomainEvent;

import java.util.List;

public interface DomainEventPublisher {
    void publish(BaseDomainEvent event);
    void publishAll(List<? extends BaseDomainEvent> events);
}
