package com.sprint.mopl.conversation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.dto.ConversationDto;
import com.sprint.mopl.conversation.application.dto.ConversationRow;
import com.sprint.mopl.conversation.application.dto.DirectMessageRow;
import com.sprint.mopl.conversation.domain.ConversationErrorCode;
import com.sprint.mopl.user.application.port.in.UserReader;
import com.sprint.mopl.user.domain.UserErrorCode;

@ExtendWith(MockitoExtension.class)
class ConversationFacadeTest {

    @Mock
    private ConversationService conversationService;

    @Mock
    private UserReader userReader;

    @InjectMocks
    private ConversationFacade conversationFacade;

    private final UserSummary me = new UserSummary(UUID.randomUUID(), "나", null);
    private final UserSummary other = new UserSummary(UUID.randomUUID(), "상대", null);
    private final UUID conversationId = UUID.randomUUID();

    @Test
    @DisplayName("대화방을 만들면 상대 회원의 정보를 넣고 마지막 메시지는 비운다")
    void createFillsOtherUser() {
        ConversationCreateCommand command = new ConversationCreateCommand(me.userId(), other.userId());
        given(userReader.getSummary(other.userId())).willReturn(other);
        given(conversationService.create(command))
            .willReturn(new ConversationRow(conversationId, other.userId(), null, false));

        assertThat(conversationFacade.create(command))
            .isEqualTo(new ConversationDto(conversationId, other, null, false));
    }

    @Test
    @DisplayName("동시에 만들어 중복이면 먼저 만들어진 대화방을 찾아 돌려준다")
    void createReturnsConversationMadeAtTheSameTime() {
        ConversationCreateCommand command = new ConversationCreateCommand(me.userId(), other.userId());
        given(userReader.getSummary(other.userId())).willReturn(other);
        given(conversationService.create(command))
            .willThrow(new MoplException(ConversationErrorCode.CONVERSATION_ALREADY_EXISTS));
        given(conversationService.getConversationWith(me.userId(), other.userId()))
            .willReturn(new ConversationRow(conversationId, other.userId(), null, false));

        assertThat(conversationFacade.create(command))
            .isEqualTo(new ConversationDto(conversationId, other, null, false));
    }

    @Test
    @DisplayName("없는 회원이면 대화방을 만들거나 찾지 않는다")
    void missingUserFails() {
        given(userReader.getSummary(other.userId())).willThrow(new MoplException(UserErrorCode.USER_NOT_FOUND));

        assertThatThrownBy(() -> conversationFacade.create(new ConversationCreateCommand(me.userId(), other.userId())))
            .hasMessage(UserErrorCode.USER_NOT_FOUND.getMessage());
        assertThatThrownBy(() -> conversationFacade.getConversationWith(me.userId(), other.userId()))
            .hasMessage(UserErrorCode.USER_NOT_FOUND.getMessage());
        verifyNoInteractions(conversationService);
    }

    @Test
    @DisplayName("상대가 보낸 마지막 메시지는 보낸 사람이 상대, 받는 사람이 나다")
    void fillsUsersOfReceivedMessage() {
        ConversationDto found = getConversationWithMessage(other, me);

        assertThat(found.with()).isEqualTo(other);
        assertThat(found.hasUnread()).isTrue();
        assertThat(found.lastestMessage().sender()).isEqualTo(other);
        assertThat(found.lastestMessage().receiver()).isEqualTo(me);
        assertThat(found.lastestMessage().content()).isEqualTo("안녕하세요");
    }

    @Test
    @DisplayName("내가 보낸 마지막 메시지는 보낸 사람이 나, 받는 사람이 상대다")
    void fillsUsersOfSentMessage() {
        ConversationDto found = getConversationWithMessage(me, other);

        assertThat(found.lastestMessage().sender()).isEqualTo(me);
        assertThat(found.lastestMessage().receiver()).isEqualTo(other);
    }

    private ConversationDto getConversationWithMessage(UserSummary sender, UserSummary receiver) {
        DirectMessageRow message = new DirectMessageRow(
            UUID.randomUUID(), conversationId, Instant.now(), sender.userId(), receiver.userId(), "안녕하세요");
        given(conversationService.getConversation(conversationId, me.userId()))
            .willReturn(new ConversationRow(conversationId, other.userId(), message, true));
        given(userReader.getSummary(me.userId())).willReturn(me);
        given(userReader.getSummary(other.userId())).willReturn(other);
        return conversationFacade.getConversation(conversationId, me.userId());
    }
}
