package com.sprint.mopl.conversation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.dto.ConversationDto;
import com.sprint.mopl.conversation.application.dto.DirectMessageDto;
import com.sprint.mopl.conversation.application.service.ConversationFacade;

@SpringBootTest
@Import({PostgresTestConfig.class, ConversationIntegrationTest.TestUsers.class})
@Transactional
class ConversationIntegrationTest {

    @Autowired
    private ConversationFacade facade;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TestUsers users;

    private UserSummary first;
    private UserSummary second;

    @BeforeEach
    void setUp() {
        first = users.insert("민지");
        second = users.insert("지훈");
    }

    @Test
    @DisplayName("새 대화방에는 두 회원이 참여하고 상대 정보만 보이며 메시지와 안 읽은 표시가 없다")
    void createEmptyConversation() {
        ConversationDto created = create(first, second);
        flushAndClear();

        assertThat(created.id()).isNotNull();
        assertThat(created).isEqualTo(new ConversationDto(created.id(), second, null, false));
        assertThat(jdbc.queryForList("SELECT id FROM conversations WHERE id = ? AND last_message_id IS NULL",
            UUID.class, created.id())).containsExactly(created.id());
        assertThat(jdbc.queryForList("SELECT user_id FROM user_conversations WHERE conversation_id = ? AND NOT has_unread",
            UUID.class, created.id())).containsExactlyInAnyOrder(first.userId(), second.userId());
        assertThat(facade.getConversationWith(second.userId(), first.userId()))
            .isEqualTo(new ConversationDto(created.id(), first, null, false));
    }

    @Test
    @DisplayName("같은 방향과 반대 방향으로 다시 만들어도 같은 방 하나와 참여자 두 명만 남는다")
    void reuseConversationInBothDirections() {
        UUID id = create(first, second).id();
        flushAndClear();

        assertThat(create(first, second)).isEqualTo(new ConversationDto(id, second, null, false));
        assertThat(create(second, first)).isEqualTo(new ConversationDto(id, first, null, false));
        flushAndClear();

        assertThat(jdbc.queryForList("SELECT id FROM conversations", UUID.class)).containsExactly(id);
        assertThat(jdbc.queryForList("SELECT user_id FROM user_conversations WHERE conversation_id = ?", UUID.class, id))
            .containsExactlyInAnyOrder(first.userId(), second.userId());
    }

    @Test
    @DisplayName("없는 회원과 만들면 404이고 방을 저장하지 않는다")
    void createWithUnknownUser() {
        ConversationCreateCommand command = new ConversationCreateCommand(first.userId(), UUID.randomUUID());
        assertStatus(HttpStatus.NOT_FOUND, () -> facade.create(command));
        assertNoConversationSaved();
    }

    @Test
    @DisplayName("없는 회원과의 대화를 찾으면 404이고 방을 저장하지 않는다")
    void findWithUnknownUser() {
        assertStatus(HttpStatus.NOT_FOUND, () -> facade.getConversationWith(first.userId(), UUID.randomUUID()));
        assertNoConversationSaved();
    }

    @Test
    @DisplayName("자기 자신과 만들면 400이고 방을 저장하지 않는다")
    void rejectSelfConversation() {
        assertStatus(HttpStatus.BAD_REQUEST, () -> create(first, first));
        assertNoConversationSaved();
    }

    @Test
    @DisplayName("두 회원이 모두 있어도 서로 대화한 방이 없으면 찾기는 404다")
    void findWithoutSharedConversation() {
        create(first, users.insert("수빈"));
        flushAndClear();
        assertStatus(HttpStatus.NOT_FOUND, () -> facade.getConversationWith(first.userId(), second.userId()));
    }

    @Test
    @DisplayName("참여하지 않은 회원이 방 ID로 조회하면 403이다")
    void rejectNonParticipant() {
        UUID id = create(first, second).id();
        flushAndClear();
        UserSummary outsider = users.insert("수빈");
        assertStatus(HttpStatus.FORBIDDEN, () -> facade.getConversation(id, outsider.userId()));
    }

    @Test
    @DisplayName("없는 방 ID로 조회하면 404다")
    void getUnknownConversation() {
        assertStatus(HttpStatus.NOT_FOUND, () -> facade.getConversation(UUID.randomUUID(), first.userId()));
    }

    @Test
    @DisplayName("최신 메시지의 발신자와 수신자는 그대로이고 상대와 안 읽은 표시는 조회자에 따라 다르다")
    void readLatestMessageFromBothSides() {
        UUID id = create(first, second).id();
        flushAndClear();
        Instant sentAt = Instant.parse("2026-12-24T12:34:56Z");
        insertMessage(id, first, second, sentAt.minusSeconds(5), "언제 만날까?");
        UUID latestId = insertMessage(id, second, first, sentAt, "세 시에 만나자");
        jdbc.update("UPDATE conversations SET last_message_id = ? WHERE id = ?", latestId, id);
        jdbc.update("UPDATE user_conversations SET has_unread = true WHERE conversation_id = ? AND user_id = ?",
            id, first.userId());

        DirectMessageDto latest = new DirectMessageDto(latestId, id, sentAt, second, first, "세 시에 만나자");
        ConversationDto receiverView = new ConversationDto(id, second, latest, true);
        ConversationDto senderView = new ConversationDto(id, first, latest, false);
        assertThat(facade.getConversation(id, first.userId())).isEqualTo(receiverView);
        assertThat(facade.getConversation(id, second.userId())).isEqualTo(senderView);
        assertThat(facade.getConversationWith(first.userId(), second.userId())).isEqualTo(receiverView);
        assertThat(facade.getConversationWith(second.userId(), first.userId())).isEqualTo(senderView);
        assertThat(create(first, second)).isEqualTo(receiverView);
        assertThat(create(second, first)).isEqualTo(senderView);

        jdbc.update("UPDATE user_conversations SET has_unread = false WHERE conversation_id = ? AND user_id = ?",
            id, first.userId());
        entityManager.clear();
        assertThat(facade.getConversation(id, first.userId())).isEqualTo(new ConversationDto(id, second, latest, false));
    }

    private ConversationDto create(UserSummary user, UserSummary other) {
        return facade.create(new ConversationCreateCommand(user.userId(), other.userId()));
    }

    private UUID insertMessage(UUID id, UserSummary sender, UserSummary receiver, Instant sentAt, String content) {
        UUID messageId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO direct_messages (id, conversation_id, sender_id, receiver_id, content, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """, messageId, id, sender.userId(), receiver.userId(), content, Timestamp.from(sentAt), Timestamp.from(sentAt));
        return messageId;
    }

    private void assertStatus(HttpStatus status, ThrowingCallable request) {
        assertThatExceptionOfType(MoplException.class).isThrownBy(request)
            .satisfies(error -> assertThat(error.getErrorCode().getStatus()).isEqualTo(status));
    }

    private void assertNoConversationSaved() {
        flushAndClear();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM conversations", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_conversations", Long.class)).isZero();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestUsers {

        private final JdbcTemplate jdbc;

        TestUsers(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        UserSummary insert(String name) {
            return insert(UUID.randomUUID(), name);
        }

        UserSummary insert(UUID id, String name) {
            jdbc.update("INSERT INTO users (id, name, email, auth_provider, created_at, updated_at) VALUES (?, ?, ?, 'LOCAL', now(), now())",
                id, name, id + "@example.com");
            return new UserSummary(id, name, null);
        }
    }
}
