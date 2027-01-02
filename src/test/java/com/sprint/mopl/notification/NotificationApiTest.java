package com.sprint.mopl.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.notification.adapter.out.persistence.NotificationRepository;
import com.sprint.mopl.notification.domain.Notification;
import com.sprint.mopl.notification.domain.NotificationLevel;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@Transactional
class NotificationApiTest {

    @Autowired
    private MockMvc mockMvc;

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
    @DisplayName("내 알림을 읽으면 본문 없이 204를 응답하고 DB에서 지워진다")
    void deleteMine() throws Exception {
        UUID target = saveNotification(me);

        mockMvc.perform(delete("/api/notifications/{id}", target).with(login(me)).with(csrf()))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        assertThat(countInDatabase(target)).isZero();
    }

    @Test
    @DisplayName("없는 알림이면 404를 응답한다")
    void deleteMissing() throws Exception {
        mockMvc.perform(delete("/api/notifications/{id}", UUID.randomUUID()).with(login(me)).with(csrf()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.exceptionName").value("NOTIFICATION_NOT_FOUND"));
    }

    @Test
    @DisplayName("다른 회원의 알림이면 403을 응답하고 알림은 남는다")
    void deleteOthers() throws Exception {
        UUID target = saveNotification(other);

        mockMvc.perform(delete("/api/notifications/{id}", target).with(login(me)).with(csrf()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.exceptionName").value("NOTIFICATION_ACCESS_DENIED"));

        assertThat(countInDatabase(target)).isOne();
    }

    @Test
    @DisplayName("로그인하지 않으면 401을 응답하고 알림은 남는다")
    void requireLogin() throws Exception {
        UUID target = saveNotification(me);

        mockMvc.perform(delete("/api/notifications/{id}", target).with(csrf()))
            .andExpect(status().isUnauthorized());

        assertThat(countInDatabase(target)).isOne();
    }

    // JwtAuthenticationFilter 가 담는 것과 같은 신원을 넣는다
    private RequestPostProcessor login(UUID userId) {
        TokenSubject subject = new TokenSubject(userId + "@example.com", "USER", userId, "session");
        return authentication(new UsernamePasswordAuthenticationToken(
            subject, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    private UUID saveNotification(UUID receiverId) {
        UUID id = notificationRepository.saveAndFlush(
            Notification.create(receiverId, "새 팔로워", "회원님이 팔로우했습니다.", NotificationLevel.INFO)).getId();
        entityManager.clear();
        return id;
    }

    private Integer countInDatabase(UUID id) {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT count(*) FROM notifications WHERE id = ?", Integer.class, id);
    }

    private UUID insertUser() {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO users (id, name, email, auth_provider, created_at, updated_at) VALUES (?, '회원', ?, 'LOCAL', now(), now())",
            id, id + "@example.com");
        return id;
    }
}
