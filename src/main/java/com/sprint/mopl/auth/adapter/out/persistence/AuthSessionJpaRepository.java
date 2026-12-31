package com.sprint.mopl.auth.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.sprint.mopl.auth.domain.AuthSession;

public interface AuthSessionJpaRepository extends JpaRepository<AuthSession, UUID> {

    boolean existsByUserIdAndSessionId(UUID userId, String sessionId);

    Optional<AuthSession> findByUserId(UUID userId);

    Optional<AuthSession> findByRefreshTokenHash(String refreshTokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
        INSERT INTO auth_sessions
            (id, user_id, session_id, refresh_token_hash, expires_at, created_at, updated_at)
        VALUES
            (:id, :userId, :sessionId, :hash, :expiresAt, :now, :now)
        ON CONFLICT (user_id) DO UPDATE SET
            session_id = EXCLUDED.session_id,
            refresh_token_hash = EXCLUDED.refresh_token_hash,
            expires_at = EXCLUDED.expires_at,
            updated_at = EXCLUDED.updated_at
        """, nativeQuery = true)
    void upsert(UUID id, UUID userId, String sessionId, String hash, Instant expiresAt, Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
        UPDATE auth_sessions
           SET refresh_token_hash = :newHash, expires_at = :expiresAt, updated_at = :now
         WHERE user_id = :userId AND refresh_token_hash = :oldHash
        """, nativeQuery = true)
    int rotateRefreshToken(UUID userId, String oldHash, String newHash, Instant expiresAt, Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from AuthSession s where s.refreshTokenHash = :hash")
    void deleteByRefreshTokenHash(String hash);

    void deleteByUserId(UUID userId);
}
