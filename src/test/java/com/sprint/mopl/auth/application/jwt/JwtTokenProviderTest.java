package com.sprint.mopl.auth.application.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.WeakKeyException;

import com.sprint.mopl.auth.application.dto.TokenSubject;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes";

    private final TokenSubject subject = new TokenSubject("user@example.com", "USER", UUID.randomUUID());
    private final JwtTokenProvider provider = new JwtTokenProvider(new JwtProperties(SECRET, 60_000, 120_000));

    @Test
    @DisplayName("액세스 토큰에는 회원 정보와 액세스 만료 시간이 담긴다")
    void accessTokenHoldsSubject() {
        Claims claims = parse(provider.generateAccessToken(subject), SECRET);

        assertThat(claims.getSubject()).isEqualTo(subject.email());
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
        assertThat(claims.get("userId", String.class)).isEqualTo(subject.userId().toString());
        assertThat(claims.get("tokenType", String.class)).isEqualTo("ACCESS_TOKEN");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(60_000);
    }

    @Test
    @DisplayName("리프레시 토큰은 종류와 만료 시간이 액세스 토큰과 다르다")
    void refreshTokenUsesRefreshExpiration() {
        Claims claims = parse(provider.generateRefreshToken(subject), SECRET);

        assertThat(claims.get("tokenType", String.class)).isEqualTo("REFRESH_TOKEN");
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(120_000);
    }

    @Test
    @DisplayName("다른 비밀키로는 토큰을 검증할 수 없다")
    void otherKeyCannotVerify() {
        String token = provider.generateAccessToken(subject);

        assertThatExceptionOfType(SignatureException.class)
            .isThrownBy(() -> parse(token, "another-secret-key-that-is-32-bytes-long"));
    }

    @Test
    @DisplayName("비밀키가 32바이트보다 짧으면 토큰을 만들 수 없다")
    void shortSecretFails() {
        JwtTokenProvider weak = new JwtTokenProvider(new JwtProperties("short", 60_000, 120_000));

        assertThatExceptionOfType(WeakKeyException.class)
            .isThrownBy(() -> weak.generateAccessToken(subject));
    }

    private Claims parse(String token, String secret) {
        return Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
