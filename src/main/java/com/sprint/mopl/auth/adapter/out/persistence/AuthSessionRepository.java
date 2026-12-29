package com.sprint.mopl.auth.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.auth.domain.AuthSession;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    boolean existsByUserIdAndSessionId(UUID userId, String sessionId);

    Optional<AuthSession> findByUserId(UUID userId);

    Optional<AuthSession> findByRefreshTokenHash(String refreshTokenHash);
}
