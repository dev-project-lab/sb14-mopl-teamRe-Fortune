package com.sprint.mopl.directmessage.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record DirectMessageCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
