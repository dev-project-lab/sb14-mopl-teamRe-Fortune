package com.sprint.mopl.auth.application.jwt;

import static org.assertj.core.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import io.jsonwebtoken.security.WeakKeyException;

import com.sprint.mopl.common.dto.TokenSubject;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes";

    private final TokenSubject subject = new TokenSubject(
        "user@example.com", "USER", UUID.randomUUID(), UUID.randomUUID().toString());
    private final JwtTokenProvider provider = new JwtTokenProvider(new JwtProperties(SECRET, 60_000, 120_000));

    @Test
    @DisplayName("액세스 토큰에는 회원 정보와 액세스 만료 시간이 담긴다")
    void accessTokenHoldsSubject() {
        Claims claims = parse(provider.generateAccessToken(subject), SECRET);

        assertThat(claims.getSubject()).isEqualTo(subject.email());
        assertThat(claims.get("role", String.class)).isEqualTo("USER");
        assertThat(claims.get("userId", String.class)).isEqualTo(subject.userId().toString());
        assertThat(claims.get("tokenType", String.class)).isEqualTo("ACCESS_TOKEN");
        assertThat(claims.get("sessionId", String.class)).isEqualTo(subject.sessionId());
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
    @DisplayName("비밀키가 32바이트보다 짧으면 생성 시점에 실패한다")
    void shortSecretFails() {
        assertThatExceptionOfType(WeakKeyException.class)
            .isThrownBy(() -> new JwtTokenProvider(new JwtProperties("short", 60_000, 120_000)));
    }

    @Test
    @DisplayName("getClaims 는 자신이 발급한 토큰의 claim 을 돌려준다")
    void getClaimsReturnsPayload() {
        Claims claims = provider.getClaims(provider.generateAccessToken(subject));

        assertThat(claims.getSubject()).isEqualTo(subject.email());
    }

    @Test
    @DisplayName("만료된 토큰은 getClaims 에서 예외가 발생한다")
    void expiredTokenFails() {
        JwtTokenProvider expired = new JwtTokenProvider(new JwtProperties(SECRET, -60_000, 120_000));
        String token = expired.generateAccessToken(subject);

        assertThatExceptionOfType(ExpiredJwtException.class)
            .isThrownBy(() -> provider.getClaims(token));
    }

    @Test
    @DisplayName("같은 정보로 바로 다시 발급해도 토큰마다 고유한 ID 가 있어 서로 다르다")
    void tokensAreUnique() {
        String first = provider.generateRefreshToken(subject);
        String second = provider.generateRefreshToken(subject);

        assertThat(first).isNotEqualTo(second);
        assertThat(provider.getClaims(first).getId()).isNotEqualTo(provider.getClaims(second).getId());
    }

    private Claims parse(String token, String secret) {
        return Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
}
