package com.sprint.mopl.user.application.dto;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
    UUID id,
    String email,
    String name,
    String profileImageUrl,
    String role,
    boolean locked,
    Instant createdAt
) {
}
