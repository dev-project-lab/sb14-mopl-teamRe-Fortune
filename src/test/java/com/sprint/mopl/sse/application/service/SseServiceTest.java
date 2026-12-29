package com.sprint.mopl.sse.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.web.MockAsyncContext;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter.SseEventBuilder;

import com.sprint.mopl.common.config.SchedulingConfig;
import com.sprint.mopl.sse.adapter.out.InMemorySseEmitterStore;
import com.sprint.mopl.sse.application.port.out.SseEmitterStore;

class SseServiceTest {

    private static final UUID JIYOUNG = UUID.randomUUID();
    private static final UUID MINSU = UUID.randomUUID();

    private final SseEmitterStore store = new InMemorySseEmitterStore();
    private final SseService sseService = new SseService(store);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestController(sseService)).build();

    @Test
    @DisplayName("연결에는 시간 제한이 없다")
    void connectWithoutTimeout() {
        SseEmitter emitter = sseService.connect(JIYOUNG);

        assertThat(emitter.getTimeout()).isZero();
        assertThat(store.findAll(JIYOUNG)).containsExactly(emitter);
    }

    @Test
    @DisplayName("연결하면 이벤트를 기다리지 않고 바로 200과 신호를 받는다")
    void sendOnConnect() throws Exception {
        MvcResult tab = open(JIYOUNG);

        assertThat(tab.getResponse().isCommitted()).isTrue(); // 200 이 이미 나갔다
        assertThat(received(tab)).isEqualTo(":connected\n\n");
    }

    @Test
    @DisplayName("한 회원이 탭 두 개로 연결하면 두 곳 모두 이벤트를 받는다")
    void sendToAllTabs() throws Exception {
        MvcResult tab1 = open(JIYOUNG);
        MvcResult tab2 = open(JIYOUNG);

        sseService.send(JIYOUNG, "notifications", Map.of("title", "new follower"));

        assertThat(received(tab1)).contains("event:notifications", "{\"title\":\"new follower\"}");
        assertThat(received(tab2)).contains("event:notifications", "{\"title\":\"new follower\"}");
    }

    @Test
    @DisplayName("다른 회원에게는 이벤트가 가지 않는다")
    void doNotSendToOthers() throws Exception {
        MvcResult jiyoung = open(JIYOUNG);
        MvcResult minsu = open(MINSU);

        sseService.send(JIYOUNG, "notifications", Map.of("title", "new follower"));

        assertThat(received(jiyoung)).contains("event:notifications");
        assertThat(received(minsu)).doesNotContain("event:notifications");
    }

    @Test
    @DisplayName("연결이 끝나면 그 연결만 저장소에서 지워진다")
    void removeWhenCompleted() throws Exception {
        MvcResult tab1 = open(JIYOUNG);
        open(JIYOUNG);
        SseEmitter remaining = store.findAll(JIYOUNG).get(1);

        ((MockAsyncContext) tab1.getRequest().getAsyncContext()).complete();

        assertThat(store.findAll(JIYOUNG)).containsExactly(remaining);
    }

    @Test
    @DisplayName("끊긴 연결은 지우고 나머지 연결에는 계속 보낸다")
    void keepSendingWhenOneFails() throws Exception {
        SseEmitter disconnected = mock(SseEmitter.class);
        SseEmitter alreadyCompleted = mock(SseEmitter.class);
        SseEmitter alive = mock(SseEmitter.class);
        willThrow(new IOException("Broken pipe")).given(disconnected).send(any(SseEventBuilder.class));
        willThrow(new IllegalStateException("completed")).given(alreadyCompleted).send(any(SseEventBuilder.class));
        store.add(JIYOUNG, disconnected);
        store.add(JIYOUNG, alreadyCompleted);
        store.add(JIYOUNG, alive);

        sseService.send(JIYOUNG, "notifications", Map.of("title", "new follower"));

        verify(alive).send(any(SseEventBuilder.class));
        assertThat(store.findAll(JIYOUNG)).containsExactly(alive);
    }

    @Test
    @DisplayName("접속하지 않은 회원에게 보내면 아무 일도 일어나지 않는다")
    void sendToOfflineUser() {
        sseService.send(JIYOUNG, "notifications", Map.of("title", "new follower"));

        assertThat(store.findAll(JIYOUNG)).isEmpty();
    }

    @Test
    @DisplayName("신호는 모든 회원의 모든 연결에 가고, 화면이 이벤트로 받지 않는다")
    void sendHeartbeatToAll() throws Exception {
        MvcResult jiyoungTab1 = open(JIYOUNG);
        MvcResult jiyoungTab2 = open(JIYOUNG);
        MvcResult minsu = open(MINSU);

        sseService.sendHeartbeat();

        for (MvcResult tab : List.of(jiyoungTab1, jiyoungTab2, minsu)) {
            assertThat(received(tab)).contains(":heartbeat").doesNotContain("event:", "data:"); // : 로 시작하면 주석이다
        }
    }

    @Test
    @DisplayName("신호를 보내다 실패한 연결은 지우고 나머지에는 계속 보낸다")
    void removeDisconnectedOnHeartbeat() throws Exception {
        SseEmitter disconnected = mock(SseEmitter.class);
        SseEmitter alive = mock(SseEmitter.class);
        willThrow(new IOException("Broken pipe")).given(disconnected).send(any(SseEventBuilder.class));
        store.add(JIYOUNG, disconnected);
        store.add(JIYOUNG, alive);

        sseService.sendHeartbeat();

        verify(alive).send(any(SseEventBuilder.class));
        assertThat(store.findAll(JIYOUNG)).containsExactly(alive);
    }

    @Test
    @DisplayName("신호는 화면이 다시 연결하는 45초보다 짧은 간격으로 저절로 나간다")
    void heartbeatIsScheduled() {
        try (var context = new AnnotationConfigApplicationContext(
            SchedulingConfig.class, InMemorySseEmitterStore.class, SseService.class)) {

            Set<ScheduledTask> tasks = context.getBean(ScheduledTaskHolder.class).getScheduledTasks();

            assertThat(tasks).singleElement().satisfies(task -> {
                assertThat(task.toString()).contains("SseService.sendHeartbeat");
                assertThat(((IntervalTask) task.getTask()).getIntervalDuration()).isLessThan(Duration.ofSeconds(45));
            });
        }
    }

    private MvcResult open(UUID userId) throws Exception {
        return mockMvc.perform(get("/test/sse/{userId}", userId)).andReturn();
    }

    private static String received(MvcResult tab) throws Exception {
        return tab.getResponse().getContentAsString();
    }

    // GET /api/sse 는 로그인한 회원을 받는 방법(#25)이 생긴 뒤에 만들어서, 테스트용 주소로 연다
    @RestController
    record TestController(SseService sseService) {

        @GetMapping("/test/sse/{userId}")
        SseEmitter connect(@PathVariable UUID userId) {
            return sseService.connect(userId);
        }
    }
}
