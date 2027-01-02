package com.sprint.mopl.common.dto;

import java.util.UUID;

public record TokenSubject(
    String email,
    String role,
    UUID userId,
    String sessionId
) {
}
