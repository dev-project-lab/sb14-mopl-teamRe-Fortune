package com.sprint.mopl.auth.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.sprint.mopl.auth.domain.AuthSession;

public interface AuthSessionRepository {
    AuthSession save(AuthSession session);

    Optional<AuthSession> findByUserId(UUID userId);

    Optional<AuthSession> findByRefreshTokenHash(String hash);

    boolean existsByUserIdAndSessionId(UUID userId, String sessionId);

    void upsert(UUID userId, String sessionId, String refreshTokenHash, Instant expiresAt);

    boolean rotateRefreshToken(UUID userId, String oldHash, String newHash, Instant expiresAt);

    void deleteByRefreshTokenHash(String hash);

    void deleteByUserId(UUID userId);
}
