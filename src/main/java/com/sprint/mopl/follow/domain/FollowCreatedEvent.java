package com.sprint.mopl.follow.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record FollowCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
