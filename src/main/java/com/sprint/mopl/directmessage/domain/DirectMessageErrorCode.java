package com.sprint.mopl.directmessage.domain;

import org.springframework.http.HttpStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.ErrorCode;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum DirectMessageErrorCode implements ErrorCode {
    DIRECT_MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "다이렉트 메시지를 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}
