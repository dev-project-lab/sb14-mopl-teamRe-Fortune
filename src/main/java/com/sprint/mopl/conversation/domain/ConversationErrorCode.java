package com.sprint.mopl.conversation.domain;

import org.springframework.http.HttpStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

import com.sprint.mopl.common.exception.ErrorCode;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum ConversationErrorCode implements ErrorCode {
    CONVERSATION_NOT_FOUND(HttpStatus.NOT_FOUND, "대화방을 찾을 수 없습니다."),
    DIRECT_MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "다이렉트 메시지를 찾을 수 없습니다."),
    SELF_CONVERSATION_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자기 자신과는 대화할 수 없습니다."),
    CONVERSATION_ACCESS_DENIED(HttpStatus.FORBIDDEN, "참여하지 않은 대화방입니다."),
    CONVERSATION_ALREADY_EXISTS(HttpStatus.CONFLICT, "이미 있는 대화방입니다.");

    private final HttpStatus status;
    private final String message;
}
