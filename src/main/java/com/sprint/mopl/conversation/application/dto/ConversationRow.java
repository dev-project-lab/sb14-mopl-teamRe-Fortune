package com.sprint.mopl.conversation.application.dto;

import java.util.UUID;

import com.sprint.mopl.common.dto.UserSummary;

/**
 * 회원 정보를 채우기 전의 대화방. 회원은 ID만 담고, ConversationFacade 가 ConversationDto 로 바꾼다.
 */
public record ConversationRow(
    UUID id,
    UUID withUserId,
    DirectMessageRow lastestMessage,
    boolean hasUnread
) {

    public ConversationDto toDto(UserSummary with, DirectMessageDto message) {
        return new ConversationDto(id, with, message, hasUnread);
    }
}
