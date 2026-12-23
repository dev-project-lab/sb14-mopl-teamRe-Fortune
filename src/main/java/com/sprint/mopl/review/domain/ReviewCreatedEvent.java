package com.sprint.mopl.review.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record ReviewCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
