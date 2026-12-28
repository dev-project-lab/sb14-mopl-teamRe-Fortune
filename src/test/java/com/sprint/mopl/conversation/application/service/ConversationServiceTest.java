package com.sprint.mopl.conversation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.sprint.mopl.common.exception.ErrorCode;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.conversation.adapter.out.persistence.ConversationRepository;
import com.sprint.mopl.conversation.adapter.out.persistence.DirectMessageRepository;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.dto.ConversationRow;
import com.sprint.mopl.conversation.domain.ConversationErrorCode;
import com.sprint.mopl.conversation.domain.DirectMessage;

@SpringBootTest
@Import(PostgresTestConfig.class)
@Transactional
class ConversationServiceTest {

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private DirectMessageRepository directMessageRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID me;
    private UUID other;

    @BeforeEach
    void setUp() {
        me = insertUser();
        other = insertUser();
    }

    @Test
    @DisplayName("새 대화방은 참여자가 두 명이고 마지막 메시지와 안 읽은 메시지가 없다")
    void createNewConversation() {
        ConversationRow created = create(me, other);

        assertThat(created.id()).isNotNull();
        assertThat(created.withUserId()).isEqualTo(other);
        assertThat(created.lastestMessage()).isNull();
        assertThat(created.hasUnread()).isFalse();
        assertThat(jdbcTemplate.queryForList(
            "SELECT user_id FROM user_conversations WHERE conversation_id = ?", UUID.class, created.id()))
            .containsExactlyInAnyOrder(me, other);
    }

    @Test
    @DisplayName("이미 있는 상대와 또 만들면 상대가 만들어도 기존 대화방을 돌려준다")
    void createReturnsExistingConversation() {
        ConversationRow first = create(me, other);

        ConversationRow again = create(me, other);
        ConversationRow byOther = create(other, me);

        assertThat(again.id()).isEqualTo(first.id());
        assertThat(byOther.id()).isEqualTo(first.id());
        assertThat(byOther.withUserId()).isEqualTo(me);
    }

    @Test
    @DisplayName("자기 자신과는 대화방을 만들 수 없다")
    void createWithSelfFails() {
        assertError(() -> conversationService.create(new ConversationCreateCommand(me, me)),
            ConversationErrorCode.SELF_CONVERSATION_NOT_ALLOWED);
    }

    @Test
    @DisplayName("상대로 대화방을 찾고, 없으면 찾을 수 없다고 알린다")
    void findConversationWith() {
        assertError(() -> conversationService.getConversationWith(me, other),
            ConversationErrorCode.CONVERSATION_NOT_FOUND);

        ConversationRow created = create(me, other);

        assertThat(conversationService.getConversationWith(me, other)).isEqualTo(created);
    }

    @Test
    @DisplayName("참여하지 않은 대화방은 조회할 수 없다")
    void getConversationByOutsiderFails() {
        ConversationRow created = create(me, other);

        assertError(() -> conversationService.getConversation(created.id(), insertUser()),
            ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
    }

    @Test
    @DisplayName("없는 대화방은 찾을 수 없다고 알린다")
    void getMissingConversationFails() {
        assertError(() -> conversationService.getConversation(UUID.randomUUID(), me),
            ConversationErrorCode.CONVERSATION_NOT_FOUND);
    }

    @Test
    @DisplayName("마지막 메시지와 내 쪽의 안 읽은 메시지 여부를 돌려준다")
    void getConversationWithLastMessage() {
        ConversationRow created = create(me, other);
        DirectMessage message = directMessageRepository.saveAndFlush(DirectMessage.create(
            conversationRepository.getReferenceById(created.id()), other, me, "안녕하세요"));
        jdbcTemplate.update("UPDATE conversations SET last_message_id = ? WHERE id = ?", message.getId(), created.id());
        jdbcTemplate.update("UPDATE user_conversations SET has_unread = true WHERE conversation_id = ? AND user_id = ?",
            created.id(), me);
        entityManager.clear();

        ConversationRow mine = conversationService.getConversation(created.id(), me);
        ConversationRow others = conversationService.getConversation(created.id(), other);

        assertThat(mine.lastestMessage().id()).isEqualTo(message.getId());
        assertThat(mine.lastestMessage().conversationId()).isEqualTo(created.id());
        assertThat(mine.lastestMessage().senderId()).isEqualTo(other);
        assertThat(mine.lastestMessage().receiverId()).isEqualTo(me);
        assertThat(mine.lastestMessage().content()).isEqualTo("안녕하세요");
        assertThat(mine.hasUnread()).isTrue();
        assertThat(others.hasUnread()).isFalse();
    }

    // 저장한 것을 DB에서 다시 읽도록 비운다
    private ConversationRow create(UUID userId, UUID withUserId) {
        ConversationRow created = conversationService.create(new ConversationCreateCommand(userId, withUserId));
        entityManager.flush();
        entityManager.clear();
        return created;
    }

    // User Entity 에 아직 필드가 없어 SQL로 넣는다
    private UUID insertUser() {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO users (id, name, email, auth_provider, created_at, updated_at) VALUES (?, '회원', ?, 'LOCAL', now(), now())",
            id, id + "@example.com");
        return id;
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
            .isInstanceOfSatisfying(MoplException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
