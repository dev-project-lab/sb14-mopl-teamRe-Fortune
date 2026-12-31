package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import com.sprint.mopl.auth.adapter.out.persistence.AuthSessionJpaRepository;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserRole;

/**
 * 관리자의 권한 변경, 계정 잠금 API 테스트.
 * 로그아웃 처리는 커밋 뒤에 실행되므로 테스트에 @Transactional 을 붙이지 않는다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class UserAdminApiTest {

    private static final String PASSWORD = "password1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthSessionJpaRepository authSessionRepository;

    private final List<UUID> createdUserIds = new ArrayList<>();

    private User target;
    private String adminToken;
    private String targetToken;

    @BeforeEach
    void setUp() throws Exception {
        User admin = createUser(UserRole.ADMIN);
        target = createUser(UserRole.USER);
        adminToken = signIn(admin);
        targetToken = signIn(target);
    }

    @AfterEach
    void deleteCreatedData() {
        createdUserIds.forEach(userId -> authSessionRepository.findByUserId(userId)
            .ifPresent(authSessionRepository::delete));
        userRepository.deleteAllById(createdUserIds);
    }

    @Test
    @DisplayName("권한을 바꾸면 204를 응답하고 대상 회원은 로그아웃된다")
    void changeRoleSignsOutTarget() throws Exception {
        change(adminToken, "role", "{\"role\":\"ADMIN\"}")
            .andExpect(status().isNoContent());

        assertThat(find(target).getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(authSessionRepository.findByUserId(target.getId())).isEmpty();
        change(targetToken, "role", "{\"role\":\"USER\"}")
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("같은 권한으로 바꾸면 로그인이 유지된다")
    void sameRoleKeepsSession() throws Exception {
        change(adminToken, "role", "{\"role\":\"USER\"}")
            .andExpect(status().isNoContent());

        assertThat(authSessionRepository.findByUserId(target.getId())).isPresent();
    }

    @Test
    @DisplayName("없는 권한을 보내면 400을 응답하고 권한을 바꾸지 않는다")
    void unknownRoleFails() throws Exception {
        change(adminToken, "role", "{\"role\":\"MANAGER\"}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("권한은 ADMIN 또는 USER만 가능합니다."));

        assertThat(find(target).getRole()).isEqualTo(UserRole.USER);
        assertThat(authSessionRepository.findByUserId(target.getId())).isPresent();
    }

    @Test
    @DisplayName("권한이나 잠금 상태를 보내지 않으면 400을 응답한다")
    void missingValueFails() throws Exception {
        change(adminToken, "role", "{}").andExpect(status().isBadRequest());
        change(adminToken, "locked", "{}").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("계정을 잠그면 204를 응답하고 대상 회원은 로그아웃된다")
    void lockSignsOutTarget() throws Exception {
        change(adminToken, "locked", "{\"locked\":true}")
            .andExpect(status().isNoContent());

        assertThat(find(target).isLocked()).isTrue();
        assertThat(authSessionRepository.findByUserId(target.getId())).isEmpty();
    }

    @Test
    @DisplayName("잠금을 해제하면 잠금 상태가 false 가 된다")
    void unlock() throws Exception {
        change(adminToken, "locked", "{\"locked\":true}").andExpect(status().isNoContent());

        change(adminToken, "locked", "{\"locked\":false}")
            .andExpect(status().isNoContent());

        assertThat(find(target).isLocked()).isFalse();
    }

    @Test
    @DisplayName("관리자가 아니면 403을 응답하고 아무것도 바꾸지 않는다")
    void userCannotChange() throws Exception {
        change(targetToken, "role", "{\"role\":\"ADMIN\"}").andExpect(status().isForbidden());
        change(targetToken, "locked", "{\"locked\":true}").andExpect(status().isForbidden());

        assertThat(find(target).getRole()).isEqualTo(UserRole.USER);
        assertThat(find(target).isLocked()).isFalse();
    }

    private User createUser(UserRole role) {
        User user = userRepository.saveAndFlush(User.create(
            "회원", UUID.randomUUID() + "@example.com", passwordEncoder.encode(PASSWORD), role));
        createdUserIds.add(user.getId());
        return user;
    }

    private User find(User user) {
        return userRepository.findById(user.getId()).orElseThrow();
    }

    private String signIn(User user) throws Exception {
        String body = mockMvc.perform(post("/api/auth/sign-in")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", user.getEmail())
                .param("password", PASSWORD))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private ResultActions change(String token, String field, String body) throws Exception {
        return mockMvc.perform(patch("/api/users/{userId}/" + field, target.getId())
            .with(csrf())
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }
}
