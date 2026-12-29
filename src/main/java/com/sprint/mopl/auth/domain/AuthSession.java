package com.sprint.mopl.auth.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "auth_sessions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthSession extends BaseEntity {

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 100)
    private String sessionId;

    @Column(nullable = false, length = 255)
    private String refreshTokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    private AuthSession(
        UUID userId,
        String sessionId,
        String refreshTokenHash,
        Instant expiresAt
    ) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.refreshTokenHash = refreshTokenHash;
        this.expiresAt = expiresAt;
    }

    public static AuthSession create(
        UUID userId, String sessionId,
        String refreshTokenHash, Instant expiresAt
    ) {
        return new AuthSession(userId, sessionId, refreshTokenHash, expiresAt);
    }

    public void renewSession(String sessionId, String refreshTokenHash, Instant expiresAt) {
        this.sessionId = sessionId;
        this.refreshTokenHash = refreshTokenHash;
        this.expiresAt = expiresAt;
    }
}
