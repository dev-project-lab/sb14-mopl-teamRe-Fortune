package com.sprint.mopl.user.domain;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.event.DomainEvent;

public record UserRoleChangedEvent(
    UUID eventId,
    Instant occurredAt,
    UUID userId,
    UserRole newRole
) implements DomainEvent {

    public static UserRoleChangedEvent of(UUID userId, UserRole newRole) {
        return new UserRoleChangedEvent(UUID.randomUUID(), Instant.now(), userId, newRole);
    }
}
