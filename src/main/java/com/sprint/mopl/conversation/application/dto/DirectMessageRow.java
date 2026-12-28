package com.sprint.mopl.conversation.application.dto;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.dto.UserSummary;

/**
 * 회원 정보를 채우기 전의 메시지. 회원은 ID만 담는다.
 */
public record DirectMessageRow(
    UUID id,
    UUID conversationId,
    Instant createdAt,
    UUID senderId,
    UUID receiverId,
    String content
) {

    public DirectMessageDto toDto(UserSummary sender, UserSummary receiver) {
        return new DirectMessageDto(id, conversationId, createdAt, sender, receiver, content);
    }
}
