package com.sprint.mopl.auth.application.dto;

import java.util.UUID;

public record TokenSubject(
    String email,
    String role,
    UUID userId
) {
}
