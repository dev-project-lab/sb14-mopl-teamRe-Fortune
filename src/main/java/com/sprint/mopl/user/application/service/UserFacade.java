package com.sprint.mopl.user.application.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.pagination.CursorResponse;
import com.sprint.mopl.common.storage.ImageCategory;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.dto.UserLockedUpdateCommand;
import com.sprint.mopl.user.application.dto.UserRoleUpdateCommand;
import com.sprint.mopl.user.application.dto.UserSearchCommand;
import com.sprint.mopl.user.application.dto.UserUpdateCommand;

/**
 * User 유스케이스의 진입점.
 * UserService 를 호출해 흐름을 조합한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserFacade {

    private final UserService userService;
    private final ImageStorage imageStorage;

    public UserDto signup(UserCreateCommand command) {
        return userService.create(command);
    }

    public UserDto getUser(UUID userId) {
        return userService.getUserById(userId);
    }

    public CursorResponse<UserDto> getUsers(UserSearchCommand command) {
        return userService.findUsers(command);
    }

    public UserDto updateProfile(UserUpdateCommand command, MultipartFile profile) {
        String profileKey = this.uploadProfileImage(profile);
        try {
            return userService.updateProfile(command, profileKey);
        } catch (RuntimeException exception) {
            this.imageStorage.delete(profileKey);
            throw exception;
        }

    }

    private String uploadProfileImage(MultipartFile profile) {
        if (profile == null || profile.isEmpty()) {
            return null;
        }

        String mimeType = profile.getContentType();
        String profileKey = imageStorage.generateKey(ImageCategory.PROFILE, mimeType);
        try {
            this.imageStorage.upload(profileKey, profile.getBytes(), mimeType);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        return profileKey;
    }

    public void updateUserRole(UserRoleUpdateCommand command) {
        this.userService.changeUserRole(command);
        log.info(
            "사용자 권한 변경 완료 - 대상 사용자 ID: {}, 관리자 ID: {}",
            command.userId(),
            command.principalId()
        );
    }

    public void updateUserLocked(UserLockedUpdateCommand command) {
        this.userService.changeUserLocked(command);
        log.info(
            "사용자 계정 잠금 상태 변경 완료 - 대상 사용자 ID: {}, 관리자 ID: {}",
            command.userId(),
            command.principalId()
        );
    }
}
