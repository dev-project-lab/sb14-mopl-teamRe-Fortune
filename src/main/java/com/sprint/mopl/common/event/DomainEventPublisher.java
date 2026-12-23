package com.sprint.mopl.common.event;

public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
