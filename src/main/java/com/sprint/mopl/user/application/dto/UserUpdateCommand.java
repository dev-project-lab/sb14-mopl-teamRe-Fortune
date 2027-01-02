package com.sprint.mopl.user.application.dto;

import java.util.UUID;

public record UserUpdateCommand(
    UUID principalId,
    UUID userId,
    String name
) {
}
