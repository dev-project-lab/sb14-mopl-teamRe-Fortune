package com.sprint.mopl.user.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record UserCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
