package com.sprint.mopl.user.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;
import com.sprint.mopl.common.exception.MoplException;

@Entity
@Getter
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(
        name = "uq_users_auth_provider_provider_id",
        columnNames = {"auth_provider", "provider_id"}
    )
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {
    public static final String EMAIL_UNIQUE_CONSTRAINT = "uq_users_email";

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 255, unique = true)
    private String email;

    @Column(length = 255) // 소셜 로그인 시 비밀번호 X
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(nullable = false)
    private boolean locked;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoginType authProvider;

    @Column(length = 255)
    private String providerId;

    @Column(length = 500)
    private String profileImageKey;

    @Column(length = 255)
    private String tempPasswordHash;

    @Column
    private Instant tempPasswordExpiresAt;

    private User(String name, String email, String passwordHash, UserRole role, LoginType authProvider) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.authProvider = authProvider;
        this.locked = false;
    }

    public static User create(String name, String email, String passwordHash) {
        validateName(name);
        return new User(name, email, passwordHash, UserRole.USER, LoginType.LOCAL);
    }

    public static User create(String name, String email, String passwordHash, UserRole role) {
        validateName(name);
        return new User(name, email, passwordHash, role, LoginType.LOCAL);
    }

    public static User create(String name, String email, String passwordHash, LoginType loginType) {
        validateName(name);
        return new User(name, email, passwordHash, UserRole.USER, loginType);
    }

    public void changeRole(String newRole) {
        this.role = UserRole.from(newRole);
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void changeLocked(boolean locked) {
        this.locked = locked;
    }

    public void updateProfileKey(String profileImageKey) {
        if (profileImageKey != null) {
            this.profileImageKey = profileImageKey;
        }
    }

    public void updateName(String name) {
        if (name != null && !name.isBlank()) {
            validateName(name);
            this.name = name;
        }
    }

    public void linkSocialAccount(LoginType authProvider, String providerId) {
        this.authProvider = authProvider;
        this.providerId = providerId;
    }

    // 임시 비밀번호 발급: 해시와 만료 시간은 항상 같이 변경
    public void issueTempPassword(String tempPasswordHash, Instant expiresAt) {
        this.tempPasswordHash = tempPasswordHash;
        this.tempPasswordExpiresAt = expiresAt;
    }

    // 임시 비밀번호 제거: 비밀번호를 새로 바꿨을 때 사용
    public void clearTempPassword() {
        this.tempPasswordHash = null;
        this.tempPasswordExpiresAt = null;
    }

    private static void validateName(String name) {
        if (name == null || name.isBlank() || name.length() < 2 || name.length() > 100) {
            throw new MoplException(UserErrorCode.USER_INVALID_NAME);
        }
    }
}
