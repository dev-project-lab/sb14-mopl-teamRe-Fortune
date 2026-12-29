package com.sprint.mopl.auth.application.dto;

public record ReissueResult(JwtDto jwtDto, String refreshToken) {
}
