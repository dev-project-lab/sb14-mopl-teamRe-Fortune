package com.sprint.mopl.auth.domain;

import org.springframework.http.HttpStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.ErrorCode;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum AuthErrorCode implements ErrorCode {
    TOKEN_REISSUE_FAILED(HttpStatus.UNAUTHORIZED, "액세스 토큰 재발급에 실패했습니다."),
    REFRESH_TOKEN_MISSING(HttpStatus.BAD_REQUEST, "리프레시 토큰이 전달되지 않았습니다."),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "유효하지 않은 리프레시 토큰입니다.");

    private final HttpStatus status;
    private final String message;
}
