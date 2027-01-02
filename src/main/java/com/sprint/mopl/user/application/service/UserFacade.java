package com.sprint.mopl.user.application.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.storage.ImageCategory;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.dto.UserUpdateCommand;

/**
 * User 유스케이스의 진입점.
 * UserService 를 호출해 흐름을 조합한다.
 */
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

    public UserDto updateProfile(UserUpdateCommand command, MultipartFile profile) {
        String profileKey = this.uploadProfileImage(profile);
        try {
            return userService.updateProfile(command, profileKey);
        } catch (RuntimeException exception) {
            if (profileKey != null) {
                this.imageStorage.delete(profileKey);
            }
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
}
