package com.sprint.mopl.auth.application.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.dto.ReissuedTokens;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.jwt.JwtTokenProvider;
import com.sprint.mopl.auth.application.port.out.AuthSessionRepository;
import com.sprint.mopl.auth.domain.AuthErrorCode;
import com.sprint.mopl.auth.domain.AuthSession;
import com.sprint.mopl.auth.domain.TokenType;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.MoplException;

/**
 * 인증 서비스.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {
    private final AuthSessionRepository authSessionRepository;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public TokenPair signIn(TokenSubject tokenSubject) {
        String accessToken = jwtTokenProvider.generateAccessToken(tokenSubject);
        String refreshToken = jwtTokenProvider.generateRefreshToken(tokenSubject);
        Instant expiresAt = jwtTokenProvider.getClaims(refreshToken)
            .getExpiration()
            .toInstant();
        String refreshTokenHash = this.hash(refreshToken);

        authSessionRepository.upsert(
            tokenSubject.userId(), tokenSubject.sessionId(),
            refreshTokenHash, expiresAt
        );

        log.info("[Login] - 세션 저장. UserId: {}", tokenSubject.userId());

        return new TokenPair(accessToken, refreshToken);
    }

    @Transactional
    public void signOut(String refreshToken) {
        String refreshTokenHash = this.hash(refreshToken);
        authSessionRepository.deleteByRefreshTokenHash(refreshTokenHash);
    }

    public Optional<TokenSubject> authenticate(String accessToken) {
        try {
            Claims claims = jwtTokenProvider.getClaims(accessToken);

            if (!TokenType.ACCESS_TOKEN.name().equals(claims.get("tokenType", String.class))) {
                return Optional.empty();
            }

            // 신원 정보 생성
            TokenSubject subject = new TokenSubject(
                claims.getSubject(),
                claims.get("role", String.class),
                UUID.fromString(claims.get("userId", String.class)),
                claims.get("sessionId", String.class)
            );

            boolean active = authSessionRepository.existsByUserIdAndSessionId(subject.userId(), subject.sessionId());
            log.debug("[인증] 세션 활성화 확인. active={}", active);
            return active ? Optional.of(subject) : Optional.empty();

        } catch (JwtException | IllegalArgumentException e) {
            log.debug("[인증] 실패. {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Transactional
    public ReissuedTokens reissueAccessToken(String refreshToken) {

        if (!StringUtils.hasText(refreshToken)) {
            throw new MoplException(AuthErrorCode.REFRESH_TOKEN_MISSING);
        }

        Instant now = Instant.now();

        AuthSession authSession = authSessionRepository.findByRefreshTokenHash(this.hash(refreshToken))
            .filter(session -> session.getExpiresAt().isAfter(now))
            .orElseThrow(() -> new MoplException(AuthErrorCode.INVALID_REFRESH_TOKEN));

        try {
            Claims claims = jwtTokenProvider.getClaims(refreshToken);
            UUID userId = UUID.fromString(claims.get("userId", String.class));

            TokenSubject tokenSubject = new TokenSubject(
                claims.getSubject(),
                claims.get("role", String.class),
                userId,
                authSession.getSessionId()
            );

            String newAccessToken = jwtTokenProvider.generateAccessToken(tokenSubject);
            String newRefreshToken = jwtTokenProvider.generateRefreshToken(tokenSubject);

            String oldHash = this.hash(refreshToken);
            String newHash = this.hash(newRefreshToken);

            Instant expiresAt = jwtTokenProvider.getClaims(newRefreshToken)
                .getExpiration()
                .toInstant();

            if (!authSessionRepository.rotateRefreshToken(userId, oldHash, newHash, expiresAt)) {
                throw new MoplException(AuthErrorCode.INVALID_REFRESH_TOKEN);
            }

            TokenPair tokenPair = new TokenPair(newAccessToken, newRefreshToken);

            return new ReissuedTokens(userId, tokenPair);
        } catch (JwtException | IllegalArgumentException e) {
            throw new MoplException(AuthErrorCode.TOKEN_REISSUE_FAILED);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void signOutAll(UUID userId) {
        log.info("[로그인 정보 삭제] - userId: {}", userId);
        authSessionRepository.deleteByUserId(userId);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest); // Java 17+
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", e);
        }
    }

}

