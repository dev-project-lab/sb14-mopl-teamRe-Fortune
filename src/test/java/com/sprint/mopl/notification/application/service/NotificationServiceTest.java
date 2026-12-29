package com.sprint.mopl.notification.application.service;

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
import com.sprint.mopl.notification.adapter.out.persistence.NotificationRepository;
import com.sprint.mopl.notification.domain.Notification;
import com.sprint.mopl.notification.domain.NotificationErrorCode;
import com.sprint.mopl.notification.domain.NotificationLevel;

@SpringBootTest
@Import(PostgresTestConfig.class)
@Transactional
class NotificationServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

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
    @DisplayName("내 알림을 지우면 그 알림만 DB에서 사라진다")
    void deleteMine() {
        UUID target = saveNotification(me);
        UUID another = saveNotification(me);

        notificationService.delete(target, me);
        entityManager.flush();

        assertThat(countInDatabase(target)).isZero();
        assertThat(countInDatabase(another)).isOne();
    }

    @Test
    @DisplayName("없는 알림은 찾을 수 없다고 알린다")
    void deleteMissingFails() {
        assertError(() -> notificationService.delete(UUID.randomUUID(), me),
            NotificationErrorCode.NOTIFICATION_NOT_FOUND);
    }

    @Test
    @DisplayName("다른 회원의 알림은 지울 수 없고 그대로 남는다")
    void deleteOthersFails() {
        UUID target = saveNotification(other);

        assertError(() -> notificationService.delete(target, me),
            NotificationErrorCode.NOTIFICATION_ACCESS_DENIED);
        entityManager.flush();

        assertThat(countInDatabase(target)).isOne();
    }

    private UUID saveNotification(UUID receiverId) {
        UUID id = notificationRepository.saveAndFlush(
            Notification.create(receiverId, "새 팔로워", "회원님이 팔로우했습니다.", NotificationLevel.INFO)).getId();
        entityManager.clear();
        return id;
    }

    private Integer countInDatabase(UUID id) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM notifications WHERE id = ?", Integer.class, id);
    }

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
