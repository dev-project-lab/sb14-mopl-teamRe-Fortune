package com.sprint.mopl.user.application.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.mapper.UserMapper;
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
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    private User findById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_NOT_FOUND));
    }

    public List<UserDto> findAll() {
        return userRepository.findAll()
            .stream()
            .map(user -> userMapper.toDto(user, null))
            .toList();
    }

    @Override
    public UserSummary getSummary(UUID userId) {
        User user = this.findById(userId);

        return new UserSummary(user.getId(), user.getName(), user.getProfileImageKey());
    }

    @Override
    public List<UserSummary> getSummaries(List<UUID> userIds) {
        List<User> users = userRepository.findAllById(userIds);

        return users.stream()
            .map(user -> new UserSummary(user.getId(), user.getName(), user.getProfileImageKey()))
            .toList();
    }

    @Transactional
    public UserDto create(UserCreateCommand command) {
        if (userRepository.existsByEmail(command.email())) {
            throw new MoplException(UserErrorCode.USER_EMAIL_ALREADY_EXISTS);
        }
        String encoded = passwordEncoder.encode(command.password());
        User user = User.create(command.name(), command.email(), encoded);

        try {
            User savedUser = userRepository.saveAndFlush(user);
            return userMapper.toDto(savedUser, null);
        } catch (DataIntegrityViolationException e) {
            if (this.isEmailDuplicate(e)) {
                log.warn("동시 회원가입 요청으로 인한 이메일 중복 발생");
                throw new MoplException(UserErrorCode.USER_EMAIL_ALREADY_EXISTS);
            }
            throw e;
        }
    }

    @Transactional
    public void changeRole(UUID userId, UserRole role) {
        User user = this.findById(userId);
        user.changeRole(role);
    }

    @Transactional
    public void updateLockStatus(UUID userId, boolean locked) {
        User user = this.findById(userId);
        user.changeLocked(locked);
    }

    @Transactional
    public UserDto updateProfileKey(UUID userId) {
        User user = this.findById(userId);
        String profileImageKey = "";
        user.updateProfileKey(profileImageKey);

        // TODO : 이미지 경로 반환 로직 적용 후 반환 값 수정
        return userMapper.toDto(user, null);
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

    private boolean isEmailDuplicate(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException cause
            && User.EMAIL_UNIQUE_CONSTRAINT.equalsIgnoreCase(cause.getConstraintName());
    }
}
