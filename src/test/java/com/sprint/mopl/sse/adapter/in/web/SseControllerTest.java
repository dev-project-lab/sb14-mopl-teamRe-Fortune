package com.sprint.mopl.sse.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.sse.adapter.out.InMemorySseEmitterStore;
import com.sprint.mopl.sse.application.port.out.SseEmitterStore;
import com.sprint.mopl.sse.application.service.SseService;

class SseControllerTest {

    private static final UUID USER_ID = UUID.randomUUID();

    private final SseEmitterStore store = new InMemorySseEmitterStore();
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new SseController(new SseService(store)))
        .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
        .build();

    @BeforeEach
    void login() {
        TokenSubject subject = new TokenSubject("user@example.com", "USER", USER_ID, "session");
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(subject, null));
    }

    @AfterEach
    void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("연결하면 로그인한 회원의 연결로 저장하고 200과 text/event-stream을 응답한다")
    void connect() throws Exception {
        mockMvc.perform(get("/api/sse").accept(MediaType.TEXT_EVENT_STREAM))
            .andExpect(status().isOk())
            .andExpect(request().asyncStarted())
            .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM));

        assertThat(store.findAll(USER_ID)).hasSize(1);
    }

    @Test
    @DisplayName("다시 연결할 때 화면이 보내는 LastEventId를 받아도 연결된다")
    void reconnect() throws Exception {
        mockMvc.perform(get("/api/sse").param("LastEventId", UUID.randomUUID().toString()))
            .andExpect(status().isOk())
            .andExpect(request().asyncStarted());
    }
}
