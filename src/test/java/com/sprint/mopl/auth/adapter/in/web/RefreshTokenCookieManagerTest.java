package com.sprint.mopl.auth.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import com.sprint.mopl.auth.application.jwt.JwtProperties;

class RefreshTokenCookieManagerTest {

    private final RefreshTokenCookieManager manager =
        new RefreshTokenCookieManager(new JwtProperties("secret", 60_000, 120_000));

    @Test
    @DisplayName("리프레시 쿠키는 HttpOnly, SameSite=Lax이고 리프레시 토큰만큼 유지된다")
    void createCookie() {
        ResponseCookie cookie = manager.create("token");

        assertThat(cookie.getName()).isEqualTo("REFRESH_TOKEN");
        assertThat(cookie.getValue()).isEqualTo("token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofMillis(120_000));
    }

    @Test
    @DisplayName("만료 쿠키는 같은 이름과 경로로 값을 비우고 즉시 만료된다")
    void expireCookie() {
        ResponseCookie cookie = manager.expire();

        assertThat(cookie.getName()).isEqualTo("REFRESH_TOKEN");
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}
