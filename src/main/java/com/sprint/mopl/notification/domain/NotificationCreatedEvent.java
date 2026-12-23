package com.sprint.mopl.notification.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record NotificationCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
