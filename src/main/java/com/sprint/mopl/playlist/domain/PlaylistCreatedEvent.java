package com.sprint.mopl.playlist.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record PlaylistCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
