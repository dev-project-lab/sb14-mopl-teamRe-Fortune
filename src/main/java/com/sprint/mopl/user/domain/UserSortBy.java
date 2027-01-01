package com.sprint.mopl.user.domain;

import java.util.Arrays;
import java.util.function.Function;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.pagination.CursorSort;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum UserSortBy implements CursorSort<User> {
    NAME("name", User::getName),
    EMAIL("email", User::getEmail),
    ROLE("role", user -> user.getRole().name()),
    LOCKED("isLocked", user -> String.valueOf(user.isLocked())),
    CREATED_AT("createdAt", user -> user.getCreatedAt().toString());

    String sortBy;
    Function<User, String> extractor;

    @Override
    public String extractCursor(User user) {
        return extractor.apply(user);
    }

    public static UserSortBy from(String value) {
        return Arrays.stream(values())
            .filter(sort -> sort.sortBy.equals(value))
            .findFirst()
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_INVALID_SORT));
    }
}
