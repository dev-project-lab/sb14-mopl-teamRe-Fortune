package com.sprint.mopl.watchsession.domain;

import org.springframework.http.HttpStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.ErrorCode;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum WatchSessionErrorCode implements ErrorCode {
    WATCH_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "시청 세션을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
