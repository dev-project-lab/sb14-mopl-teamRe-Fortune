package com.sprint.mopl.review.domain;

import org.springframework.http.HttpStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.ErrorCode;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum ReviewErrorCode implements ErrorCode {
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "리뷰를 찾을 수 없습니다."),
    REVIEW_NOT_OWNED(HttpStatus.FORBIDDEN, "본인이 작성한 리뷰만 수정할 수 있습니다."),
    REVIEW_UPDATE_CONFLICT(HttpStatus.CONFLICT, "다른 요청이 먼저 리뷰를 수정했습니다. 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String message;
}
