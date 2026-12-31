package com.sprint.mopl.user.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record UserLockedChangedEvent(
    UUID eventId,
    Instant occurredAt,
    UUID userId
) implements DomainEvent {

    public static UserLockedChangedEvent of(UUID userId) {
        return new UserLockedChangedEvent(UUID.randomUUID(), Instant.now(), userId);
    }
}
