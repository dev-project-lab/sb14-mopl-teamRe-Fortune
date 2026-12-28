package com.sprint.mopl.conversation.application.dto;

import java.util.UUID;

public record ConversationCreateCommand(
    UUID userId,
    UUID withUserId
) {
}
