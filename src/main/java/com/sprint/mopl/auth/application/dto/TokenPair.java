package com.sprint.mopl.auth.application.dto;

public record TokenPair(
    String accessToken,
    String refreshToken
) {
}
