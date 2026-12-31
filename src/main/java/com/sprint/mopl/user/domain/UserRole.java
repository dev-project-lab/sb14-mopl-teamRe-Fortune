package com.sprint.mopl.user.domain;

import java.util.Arrays;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.MoplException;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum UserRole {
    ADMIN, USER;

    public static UserRole from(String value) {
        return Arrays.stream(values())
            .filter(role -> role.name().equals(value))
            .findFirst()
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_INVALID_ROLE));
    }
}
