package com.sprint.mopl.conversation.application.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.dto.ConversationDto;
import com.sprint.mopl.conversation.application.dto.ConversationRow;
import com.sprint.mopl.conversation.application.dto.DirectMessageRow;
import com.sprint.mopl.conversation.domain.ConversationErrorCode;
import com.sprint.mopl.user.application.port.in.UserReader;

/**
 * Conversation 유스케이스의 진입점.
 * ConversationService 를 호출해 흐름을 조합하고, 회원 정보는 UserReader 로 채운다.
 */
@Component
@RequiredArgsConstructor
public class ConversationFacade {

    private final ConversationService conversationService;
    private final UserReader userReader;

    // 트랜잭션 안에서 부르지 않는다. 동시에 만들어 중복이 나면 기존 대화방을 다시 조회할 수 없다
    public ConversationDto create(ConversationCreateCommand command) {
        UserSummary with = userReader.getSummary(command.withUserId()); // 없는 회원이면 여기서 404
        return toDto(createOrFind(command), with, command.userId());
    }

    public ConversationDto getConversationWith(UUID userId, UUID withUserId) {
        UserSummary with = userReader.getSummary(withUserId);
        return toDto(conversationService.getConversationWith(userId, withUserId), with, userId);
    }

    public ConversationDto getConversation(UUID conversationId, UUID userId) {
        ConversationRow row = conversationService.getConversation(conversationId, userId);
        return toDto(row, userReader.getSummary(row.withUserId()), userId);
    }

    // 중복 오류가 난 트랜잭션에서는 다시 조회할 수 없어, 트랜잭션이 없는 여기서 새로 조회한다
    private ConversationRow createOrFind(ConversationCreateCommand command) {
        try {
            return conversationService.create(command);
        } catch (MoplException exception) {
            if (exception.getErrorCode() != ConversationErrorCode.CONVERSATION_ALREADY_EXISTS) {
                throw exception;
            }
            return conversationService.getConversationWith(command.userId(), command.withUserId());
        }
    }

    private ConversationDto toDto(ConversationRow row, UserSummary with, UUID userId) {
        DirectMessageRow message = row.lastestMessage();
        if (message == null) {
            return row.toDto(with, null);
        }
        UserSummary me = userReader.getSummary(userId); // 메시지가 있을 때만 내 정보도 필요하다
        boolean sentByMe = message.senderId().equals(userId);
        return row.toDto(with, sentByMe ? message.toDto(me, with) : message.toDto(with, me));
    }
}
