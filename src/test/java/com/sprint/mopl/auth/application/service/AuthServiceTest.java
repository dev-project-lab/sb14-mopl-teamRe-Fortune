package com.sprint.mopl.auth.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sprint.mopl.auth.application.dto.ReissuedTokens;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.jwt.JwtProperties;
import com.sprint.mopl.auth.application.jwt.JwtTokenProvider;
import com.sprint.mopl.auth.application.port.out.AuthSessionRepository;
import com.sprint.mopl.auth.domain.AuthErrorCode;
import com.sprint.mopl.auth.domain.AuthSession;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.MoplException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = "test-secret-key-that-is-at-least-32-bytes";

    private final JwtTokenProvider provider = new JwtTokenProvider(new JwtProperties(SECRET, 60_000, 120_000));
    private final TokenSubject subject = new TokenSubject(
        "user@example.com", "USER", UUID.randomUUID(), UUID.randomUUID().toString());

    @Mock
    private AuthSessionRepository repository;

    private AuthService authService() {
        return new AuthService(repository, provider);
    }

    @Test
    @DisplayName("로그인하면 세션 ID 와 리프레시 토큰 해시, 만료 일시를 upsert 한다")
    void signInUpsertsSession() {
        TokenPair tokens = authService().signIn(subject);

        then(repository).should().upsert(
            subject.userId(),
            subject.sessionId(),
            sha256(tokens.refreshToken()),
            provider.getClaims(tokens.refreshToken()).getExpiration().toInstant());
    }

    @Test
    @DisplayName("세션이 살아 있는 액세스 토큰이면 토큰의 신원 정보를 돌려준다")
    void authenticateActiveSession() {
        given(repository.existsByUserIdAndSessionId(subject.userId(), subject.sessionId())).willReturn(true);

        assertThat(authService().authenticate(provider.generateAccessToken(subject))).contains(subject);
    }

    @Test
    @DisplayName("세션 ID 가 저장된 것과 다르면 인증하지 않는다")
    void authenticateReplacedSession() {
        given(repository.existsByUserIdAndSessionId(subject.userId(), subject.sessionId())).willReturn(false);

        assertThat(authService().authenticate(provider.generateAccessToken(subject))).isEmpty();
    }

    @Test
    @DisplayName("리프레시 토큰으로는 인증하지 않는다")
    void authenticateRejectsRefreshToken() {
        assertThat(authService().authenticate(provider.generateRefreshToken(subject))).isEmpty();
        then(repository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("만료되었거나 형식이 잘못된 토큰은 예외 없이 인증하지 않는다")
    void authenticateRejectsInvalidToken() {
        String expired = new JwtTokenProvider(new JwtProperties(SECRET, -60_000, 120_000))
            .generateAccessToken(subject);

        assertThat(authService().authenticate(expired)).isEmpty();
        assertThat(authService().authenticate("not-a-jwt")).isEmpty();
        then(repository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("로그아웃하면 리프레시 토큰 해시가 일치하는 세션을 삭제한다")
    void signOutDeletesSession() {
        authService().signOut("refresh-token");

        then(repository).should().deleteByRefreshTokenHash(sha256("refresh-token"));
    }

    @Test
    @DisplayName("재발급하면 세션 ID 는 유지하고 리프레시 토큰 해시와 만료 일시를 새 토큰 것으로 바꾼다")
    void reissueRenewsSession() {
        String refreshToken = provider.generateRefreshToken(subject);
        AuthSession session = sessionOf(refreshToken, Instant.now().plusSeconds(60));
        given(repository.findByRefreshTokenHash(sha256(refreshToken))).willReturn(Optional.of(session));
        given(repository.rotateRefreshToken(eq(subject.userId()), eq(sha256(refreshToken)), anyString(), any()))
            .willReturn(true);

        ReissuedTokens reissued = authService().reissueAccessToken(refreshToken);

        TokenPair tokens = reissued.tokenPair();
        assertThat(reissued.userId()).isEqualTo(subject.userId());
        assertThat(provider.getClaims(tokens.accessToken()).get("tokenType", String.class))
            .isEqualTo("ACCESS_TOKEN");
        assertThat(provider.getClaims(tokens.accessToken()).get("sessionId", String.class))
            .isEqualTo(subject.sessionId());
        then(repository).should().rotateRefreshToken(
            subject.userId(),
            sha256(refreshToken),
            sha256(tokens.refreshToken()),
            provider.getClaims(tokens.refreshToken()).getExpiration().toInstant());
    }

    @Test
    @DisplayName("그 사이 세션이 바뀌어 교체하지 못하면 재발급에 실패한다")
    void reissueLosesRace() {
        String refreshToken = provider.generateRefreshToken(subject);
        given(repository.findByRefreshTokenHash(sha256(refreshToken)))
            .willReturn(Optional.of(sessionOf(refreshToken, Instant.now().plusSeconds(60))));
        given(repository.rotateRefreshToken(any(), anyString(), anyString(), any())).willReturn(false);

        assertReissueFails(refreshToken, AuthErrorCode.INVALID_REFRESH_TOKEN);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    @DisplayName("리프레시 토큰이 없으면 세션을 조회하지 않고 실패한다")
    void reissueWithoutToken(String refreshToken) {
        assertReissueFails(refreshToken, AuthErrorCode.REFRESH_TOKEN_MISSING);
        then(repository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("해시가 일치하는 세션이 없으면 재발급하지 않는다")
    void reissueUnknownToken() {
        given(repository.findByRefreshTokenHash(sha256("unknown-token"))).willReturn(Optional.empty());

        assertReissueFails("unknown-token", AuthErrorCode.INVALID_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("세션이 만료되었으면 재발급하지 않는다")
    void reissueExpiredSession() {
        String refreshToken = provider.generateRefreshToken(subject);
        AuthSession session = sessionOf(refreshToken, Instant.now().minusSeconds(1));
        given(repository.findByRefreshTokenHash(sha256(refreshToken))).willReturn(Optional.of(session));

        assertReissueFails(refreshToken, AuthErrorCode.INVALID_REFRESH_TOKEN);
        assertThat(session.getRefreshTokenHash()).isEqualTo(sha256(refreshToken));
    }

    @Test
    @DisplayName("세션이 남아 있어도 토큰이 만료되었으면 재발급하지 않는다")
    void reissueExpiredToken() {
        String expired = new JwtTokenProvider(new JwtProperties(SECRET, 60_000, -60_000))
            .generateRefreshToken(subject);
        AuthSession session = sessionOf(expired, Instant.now().plusSeconds(60));
        given(repository.findByRefreshTokenHash(sha256(expired))).willReturn(Optional.of(session));

        assertReissueFails(expired, AuthErrorCode.TOKEN_REISSUE_FAILED);
        assertThat(session.getRefreshTokenHash()).isEqualTo(sha256(expired));
    }

    private AuthSession sessionOf(String refreshToken, Instant expiresAt) {
        return AuthSession.create(subject.userId(), subject.sessionId(), sha256(refreshToken), expiresAt);
    }

    private void assertReissueFails(String refreshToken, AuthErrorCode errorCode) {
        assertThatExceptionOfType(MoplException.class)
            .isThrownBy(() -> authService().reissueAccessToken(refreshToken))
            .extracting(MoplException::getErrorCode)
            .isEqualTo(errorCode);
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
