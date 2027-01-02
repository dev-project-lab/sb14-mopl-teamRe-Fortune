package com.sprint.mopl.conversation;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.conversation.ConversationIntegrationTest.TestUsers;

@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfig.class, TestUsers.class})
@Transactional
class ConversationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestUsers users;

    private UserSummary me;
    private UserSummary other;

    @BeforeEach
    void setUp() {
        me = users.insert("민지");
        other = users.insert("지훈");
    }

    @Test
    @DisplayName("대화방을 만들면 200과 상대 정보를 응답하고, 메시지는 null이고 안 읽은 표시는 false다")
    void create() throws Exception {
        create(me, other.userId())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.with.userId").value(other.userId().toString()))
            .andExpect(jsonPath("$.with.name").value("지훈"))
            .andExpect(jsonPath("$.lastestMessage").value(nullValue()))
            .andExpect(jsonPath("$.hasUnread").value(false));
    }

    @Test
    @DisplayName("이미 있는 상대와 또 만들면 200과 기존 대화방을 응답한다")
    void createAgain() throws Exception {
        String id = createdId();

        create(me, other.userId())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @DisplayName("없는 회원과 만들면 404, 자기 자신과 만들면 400, 상대를 보내지 않으면 400을 응답한다")
    void createFails() throws Exception {
        create(me, UUID.randomUUID()).andExpect(status().isNotFound());
        create(me, me.userId())
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.exceptionName").value("SELF_CONVERSATION_NOT_ALLOWED"));
        mockMvc.perform(post("/api/conversations").with(login(me)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details.withUserId").value("대화 상대는 필수입니다."));
    }

    @Test
    @DisplayName("상대 ID로 찾으면 조회한 사람의 상대 정보가 담긴 대화방을 응답한다")
    void findWith() throws Exception {
        String id = createdId();

        mockMvc.perform(get("/api/conversations/with").with(login(other)).param("userId", me.userId().toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id))
            .andExpect(jsonPath("$.with.userId").value(me.userId().toString()));
    }

    @Test
    @DisplayName("그 회원과의 대화방이 없거나 없는 회원이면 찾기는 404를 응답한다")
    void findWithFails() throws Exception {
        for (UUID userId : List.of(other.userId(), UUID.randomUUID())) {
            mockMvc.perform(get("/api/conversations/with").with(login(me)).param("userId", userId.toString()))
                .andExpect(status().isNotFound());
        }
    }

    @Test
    @DisplayName("참여한 대화방은 200, 참여하지 않은 대화방은 403, 없는 대화방은 404를 응답한다")
    void find() throws Exception {
        String id = createdId();
        UserSummary outsider = users.insert("수빈");

        mockMvc.perform(get("/api/conversations/{id}", id).with(login(me)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.with.userId").value(other.userId().toString()));
        mockMvc.perform(get("/api/conversations/{id}", id).with(login(outsider)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.exceptionName").value("CONVERSATION_ACCESS_DENIED"));
        mockMvc.perform(get("/api/conversations/{id}", UUID.randomUUID()).with(login(me)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("로그인하지 않으면 401을 응답한다")
    void requireLogin() throws Exception {
        mockMvc.perform(get("/api/conversations/{id}", UUID.randomUUID()))
            .andExpect(status().isUnauthorized());
    }

    private String createdId() throws Exception {
        return JsonPath.read(create(me, other.userId()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions create(UserSummary user, UUID withUserId) throws Exception {
        return mockMvc.perform(post("/api/conversations").with(login(user)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"withUserId\": \"%s\"}".formatted(withUserId)));
    }

    // JwtAuthenticationFilter 가 담는 것과 같은 신원을 넣는다
    private RequestPostProcessor login(UserSummary user) {
        TokenSubject subject = new TokenSubject(user.userId() + "@example.com", "USER", user.userId(), "session");
        return authentication(new UsernamePasswordAuthenticationToken(
            subject, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }
}
