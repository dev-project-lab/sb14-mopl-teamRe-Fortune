package com.sprint.mopl.auth.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.id.uuid.UuidVersion7Strategy;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.application.port.out.AuthSessionRepository;
import com.sprint.mopl.auth.domain.AuthSession;

@Repository
@RequiredArgsConstructor
public class JpaAuthSessionAdapter implements AuthSessionRepository {
    private final AuthSessionJpaRepository repository;

    @Override
    public AuthSession save(AuthSession session) {
        return this.repository.save(session);
    }

    @Override
    public Optional<AuthSession> findByUserId(UUID userId) {
        return this.repository.findByUserId(userId);
    }

    @Override
    public Optional<AuthSession> findByRefreshTokenHash(String hash) {
        return this.repository.findByRefreshTokenHash(hash);
    }

    @Override
    public boolean existsByUserIdAndSessionId(UUID userId, String sessionId) {
        return this.repository.existsByUserIdAndSessionId(userId, sessionId);

    }

    @Override
    public void upsert(UUID userId, String sessionId, String refreshTokenHash, Instant expiresAt) {
        UUID id = UuidVersion7Strategy.INSTANCE.generateUuid(null);
        this.repository.upsert(id, userId, sessionId, refreshTokenHash, expiresAt, Instant.now());
    }

    @Override
    public boolean rotateRefreshToken(UUID userId, String oldHash, String newHash, Instant expiresAt) {
        return this.repository.rotateRefreshToken(userId, oldHash, newHash, expiresAt, Instant.now()) == 1;
    }

    @Override
    public void deleteByRefreshTokenHash(String hash) {
        this.repository.deleteByRefreshTokenHash(hash);
    }

    @Override
    public void deleteByUserId(UUID userId) {
        this.repository.deleteByUserId(userId);

    }
}
