package com.sprint.mopl.content.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record ContentCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
