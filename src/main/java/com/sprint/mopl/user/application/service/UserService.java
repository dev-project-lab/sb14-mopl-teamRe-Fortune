package com.sprint.mopl.user.application.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.port.in.UserReader;
import com.sprint.mopl.user.application.port.in.UserWriter;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;
import com.sprint.mopl.user.domain.UserRole;

/**
 * User 도메인 서비스.
 * 입력을 완전한 User Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 UserReader, UserWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements UserReader, UserWriter {

    private static final long TEMP_PASSWORD_EXPIRATION_MINUTES = 10;
    private final UserRepository userRepository;

    @Override
    public User findById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_NOT_FOUND));
    }

    @Override
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    @Transactional
    public User create(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new MoplException(UserErrorCode.USER_EMAIL_ALREADY_EXISTS);
        }

        return userRepository.save(user);
    }

    @Transactional
    public User changeRole(UUID userId, UserRole role) {
        User user = this.findById(userId);
        user.changeRole(role);

        return user;
    }

    @Transactional
    public User lock(UUID userId) {
        User user = this.findById(userId);
        user.lockAccount();

        return user;
    }

    @Transactional
    public User unlock(UUID userId) {
        User user = this.findById(userId);
        user.unlockAccount();

        return user;
    }

    @Transactional
    public User updateProfileKey(UUID userId, String profileImageKey) {
        User user = this.findById(userId);
        user.updateProfileKey(profileImageKey);

        return user;
    }

    @Transactional
    public void issueTempPassword(UUID userId, String tempPasswordHash) {
        User user = this.findById(userId);
        user.issueTempPassword(tempPasswordHash, Instant.now().plus(TEMP_PASSWORD_EXPIRATION_MINUTES, ChronoUnit.MINUTES));

    }

    @Transactional
    public void changePassword(UUID userId, String passwordHash) {
        User user = this.findById(userId);
        user.changePassword(passwordHash);
        user.clearTempPassword();
    }

    @Transactional
    public void delete(UUID userId) {
        User user = this.findById(userId);
        userRepository.delete(user);
    }
}
