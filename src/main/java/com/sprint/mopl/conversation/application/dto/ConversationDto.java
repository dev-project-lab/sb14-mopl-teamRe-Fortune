package com.sprint.mopl.conversation.application.dto;

import java.util.UUID;

import com.sprint.mopl.common.dto.UserSummary;

public record ConversationDto(
    UUID id,
    UserSummary with,
    DirectMessageDto lastestMessage, // API 명세의 철자 그대로다
    boolean hasUnread
) {
}
