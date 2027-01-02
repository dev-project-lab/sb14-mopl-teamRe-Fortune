package com.sprint.mopl.conversation.adapter.in.web.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;

public record ConversationCreateRequest(
    @NotNull(message = "대화 상대는 필수입니다.")
    UUID withUserId
) {
    public ConversationCreateCommand toCommand(UUID userId) {
        return new ConversationCreateCommand(userId, this.withUserId);
    }
}
