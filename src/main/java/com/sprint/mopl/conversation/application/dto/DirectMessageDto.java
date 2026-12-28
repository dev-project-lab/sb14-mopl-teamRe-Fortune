package com.sprint.mopl.conversation.application.dto;

import java.time.Instant;
import java.util.UUID;

import com.sprint.mopl.common.dto.UserSummary;

public record DirectMessageDto(
    UUID id,
    UUID conversationId,
    Instant createdAt,
    UserSummary sender,
    UserSummary receiver,
    String content
) {
}
