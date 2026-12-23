package com.sprint.mopl.conversation.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record ConversationCreatedEvent(
    UUID eventId,
    Instant occurredAt
) implements DomainEvent {
}
