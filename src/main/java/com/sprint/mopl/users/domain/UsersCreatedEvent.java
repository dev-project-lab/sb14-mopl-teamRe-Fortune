package com.sprint.mopl.users.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record UsersCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
