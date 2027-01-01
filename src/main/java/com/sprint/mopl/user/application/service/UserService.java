package com.sprint.mopl.user.application.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.event.DomainEventPublisher;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.pagination.CursorResponse;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.dto.UserLockedUpdateCommand;
import com.sprint.mopl.user.application.dto.UserRoleUpdateCommand;
import com.sprint.mopl.user.application.dto.UserSearchCommand;
import com.sprint.mopl.user.application.dto.UserUpdateCommand;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.application.port.in.UserReader;
import com.sprint.mopl.user.application.port.in.UserWriter;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;
import com.sprint.mopl.user.domain.UserLockedChangedEvent;
import com.sprint.mopl.user.domain.UserRole;
import com.sprint.mopl.user.domain.UserRoleChangedEvent;
import com.sprint.mopl.user.domain.UserSortBy;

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
    private final ImageStorage imageStorage;
    private final DomainEventPublisher domainEventPublisher;

    @Override
    public UserSummary getSummary(UUID userId) {
        User user = this.findById(userId);

        return this.toUserSummary(user);
    }

    @Override
    public Map<UUID, UserSummary> getSummaries(Set<UUID> userIds) {
        return userRepository.findAllById(userIds)
            .stream()
            .map(this::toUserSummary)
            .collect(Collectors.toMap(UserSummary::userId, Function.identity()));
    }

    @Override
    public UserDto getUserById(UUID userId) {
        User user = this.findById(userId);
        return this.toUserDto(user);
    }

    public CursorResponse<UserDto> findUsers(UserSearchCommand command) {
        UserSortBy sortBy = UserSortBy.from(command.sortBy());
        UserRole role = command.role() == null ? null : UserRole.from(command.role());

        List<User> searchUsers = this.userRepository.searchUsers(
            command.keyword(), command.lastSortValue(), command.lastId(),
            command.isLocked(), role,
            command.limit(), command.sortDirection(), sortBy
        );

        Long totalCount = this.userRepository.countByCondition(
            command.keyword(), command.lastSortValue(), command.lastId(),
            command.isLocked(), role
        );

        return CursorResponse.of(
            searchUsers, command.limit(),
            totalCount, sortBy, command.sortDirection(), User::getId
        ).map(this::toUserDto);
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
            return this.toUserDto(savedUser);
        } catch (DataIntegrityViolationException e) {
            if (this.isEmailDuplicate(e)) {
                log.warn("동시 회원가입 요청으로 인한 이메일 중복 발생");
                throw new MoplException(UserErrorCode.USER_EMAIL_ALREADY_EXISTS);
            }
            throw e;
        }
    }

    @Transactional
    public void changeUserRole(UserRoleUpdateCommand command) {
        User user = this.findById(command.userId());

        if (!user.getRole().name().equals(command.newRole())) {
            user.changeRole(command.newRole());
            domainEventPublisher.publish(UserRoleChangedEvent.of(user.getId(), user.getRole()));
        }
    }

    @Transactional
    public void changeUserLocked(UserLockedUpdateCommand command) {
        User user = this.findById(command.userId());
        if (user.isLocked() != command.newLocked()) {
            user.changeLocked(command.newLocked());
            domainEventPublisher.publish(UserLockedChangedEvent.of(user.getId()));
        }

    }

    @Transactional
    public UserDto updateProfile(UserUpdateCommand command, String profileKey) {
        if (!command.principalId().equals(command.userId())) {
            throw new MoplException(UserErrorCode.USER_ACCESS_DENIED);
        }
        User user = this.findById(command.userId());
        user.updateProfileKey(profileKey);
        user.updateName(command.name());
        return this.toUserDto(user);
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

    private User findById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_NOT_FOUND));
    }

    private UserDto toUserDto(User user) {
        String profileUrlPath = this.toProfileUrl(user.getProfileImageKey());
        return userMapper.toDto(user, profileUrlPath);
    }

    private UserSummary toUserSummary(User user) {
        String profileUrlPath = this.toProfileUrl(user.getProfileImageKey());
        return userMapper.toSummary(user, profileUrlPath);
    }

    private boolean isEmailDuplicate(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException cause
            && User.EMAIL_UNIQUE_CONSTRAINT.equalsIgnoreCase(cause.getConstraintName());
    }

    private String toProfileUrl(String key) {
        return key == null ? null : imageStorage.toUrl(key);
    }

}
