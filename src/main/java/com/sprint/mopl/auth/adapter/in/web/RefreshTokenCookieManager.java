package com.sprint.mopl.auth.adapter.in.web;

import java.time.Duration;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.jwt.JwtProperties;
import com.sprint.mopl.auth.domain.TokenType;

@Slf4j
@Component
@RequiredArgsConstructor
public class RefreshTokenCookieManager {
    private final JwtProperties jwtProperties;

    public ResponseCookie create(String token) {
        log.info("[CreateRefreshTokenCookie] - Start");
        ResponseCookie cookie = build(token, Duration.ofMillis(jwtProperties.refreshExpirationMs()));
        log.info("[CreateRefreshTokenCookie] - Completed");
        return cookie;
    }

    public ResponseCookie expire() {
        return build("", Duration.ZERO);
    }

    private ResponseCookie build(String token, Duration maxAge) {
        return ResponseCookie.from(TokenType.REFRESH_TOKEN.name(), token)
            .httpOnly(true)
            // .secure(true) // HTTPS
            .sameSite("Lax")
            .path("/api/auth")
            .maxAge(maxAge)
            .build();
    }
}
