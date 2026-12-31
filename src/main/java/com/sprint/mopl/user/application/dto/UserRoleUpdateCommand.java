package com.sprint.mopl.user.application.dto;

import java.util.UUID;

public record UserRoleUpdateCommand(
    UUID principalId,
    UUID userId,
    String newRole
) {
}
