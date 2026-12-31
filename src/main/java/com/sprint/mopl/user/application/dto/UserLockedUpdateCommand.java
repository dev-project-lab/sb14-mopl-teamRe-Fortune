package com.sprint.mopl.user.application.dto;

import java.util.UUID;

public record UserLockedUpdateCommand(
    UUID principalId,
    UUID userId,
    boolean newLocked
) {
}
