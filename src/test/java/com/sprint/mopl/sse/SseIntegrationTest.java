package com.sprint.mopl.sse;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.jayway.jsonpath.JsonPath;

import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.sse.application.port.out.SseEmitterStore;
import com.sprint.mopl.sse.application.service.SseService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfig.class)
class SseIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(5);
    private static final String PASSWORD = "password1";

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<UUID> userIds = new ArrayList<>();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SseService sseService;

    @Autowired
    private SseEmitterStore store;

    @AfterEach
    void cleanUp() {
        for (UUID userId : userIds) {
            store.findAll(userId).forEach(SseEmitter::complete);
            jdbc.update("delete from auth_sessions where user_id = ?", userId);
            jdbc.update("delete from users where id = ?", userId);
        }
    }

    @Test
    @DisplayName("로그인한 회원은 마지막 이벤트 식별자를 함께 보내도 시간 제한 없는 이벤트 스트림에 연결된다")
    void connectsWithLastEventId() throws Exception {
        Member member = login();

        try (Stream stream = connect(member, "?LastEventId=" + UUID.randomUUID())) {
            assertThat(store.findAll(member.id())).singleElement()
                .satisfies(emitter -> assertThat(emitter.getTimeout()).isNotPositive());
        }
    }

    @Test
    @DisplayName("인증 토큰 없이 연결하면 401을 응답한다")
    void rejectsAnonymousConnection() throws Exception {
        HttpResponse<InputStream> response = http.send(request("").build(), HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            assertThat(response.statusCode()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        }
    }

    @Test
    @DisplayName("한 회원의 두 탭이 같은 이벤트를 모두 받는다")
    void deliversToBothTabs() throws Exception {
        Member member = login();
        String data = UUID.randomUUID().toString();

        try (Stream first = connect(member); Stream second = connect(member)) {
            sseService.send(member.id(), "notice", data);

            first.awaitEvent("notice", data);
            second.awaitEvent("notice", data);
        }
    }

    @Test
    @DisplayName("다른 회원은 본인에게 보낸 후속 이벤트만 받는다")
    void isolatesMembers() throws Exception {
        Member alice = login();
        Member bob = login();
        String privateData = UUID.randomUUID().toString();
        String marker = UUID.randomUUID().toString();

        try (Stream first = connect(alice); Stream second = connect(bob)) {
            sseService.send(alice.id(), "private", privateData);
            first.awaitEvent("private", privateData);

            // 두 번째 스트림이 후속 이벤트까지 읽은 뒤 앞선 전송이 섞이지 않았는지 확인한다.
            sseService.send(bob.id(), "marker", marker);
            second.awaitEvent("marker", marker);
            assertThat(second.events).extracting(Event::name).doesNotContain("private");
            assertThat(second.events).extracting(Event::data).doesNotContain(privateData);
        }
    }

    @Test
    @DisplayName("회원이 연결을 닫으면 해당 연결이 저장소에서 사라진다")
    void removesDisconnectedStream() throws Exception {
        Member member = login();
        try (Stream stream = connect(member)) {
            assertThat(store.findAll(member.id())).hasSize(1);
        }

        // 서버는 다음 쓰기에서 클라이언트의 연결 종료를 감지할 수 있다.
        await().atMost(WAIT).untilAsserted(() -> {
            sseService.send(member.id(), "probe", "closed");
            assertThat(store.findAll(member.id())).isEmpty();
        });
    }

    @Test
    @DisplayName("이벤트 없이 1분 넘게 연결해도 신호 간격이 45초 미만이고 같은 연결에서 이벤트를 받는다")
    void keepsIdleConnectionAlive() throws Exception {
        Member member = login();
        try (Stream stream = connect(member)) {
            long previous = System.nanoTime();
            TimeUnit.SECONDS.sleep(61);
            long end = System.nanoTime();

            for (long received : stream.signals) {
                if (received > previous && received <= end) {
                    assertThat(Duration.ofNanos(received - previous)).isLessThan(Duration.ofSeconds(45));
                    previous = received;
                }
            }
            assertThat(Duration.ofNanos(end - previous)).isLessThan(Duration.ofSeconds(45));

            String data = UUID.randomUUID().toString();
            sseService.send(member.id(), "after-idle", data);
            stream.awaitEvent("after-idle", data);
        }
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private Member login() {
        String email = UUID.randomUUID() + "@example.com";
        HttpCookie csrf = RestClient.create(baseUrl()).get().uri("/api/auth/csrf-token")
            .retrieve().toBodilessEntity().getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE).stream()
            .flatMap(value -> HttpCookie.parse(value).stream())
            .filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
            .findFirst().orElseThrow();
        RestClient client = RestClient.builder().baseUrl(baseUrl())
            .defaultHeader(HttpHeaders.COOKIE, csrf.getName() + "=" + csrf.getValue())
            .defaultHeader("X-XSRF-TOKEN", csrf.getValue()).build();

        String user = client.post().uri("/api/users").contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("name", "회원", "email", email, "password", PASSWORD))
            .retrieve().body(String.class);
        UUID id = UUID.fromString(JsonPath.read(user, "$.id"));
        userIds.add(id);

        var form = new LinkedMultiValueMap<String, String>();
        form.add("username", email);
        form.add("password", PASSWORD);
        String result = client.post().uri("/api/auth/sign-in").contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form).retrieve().body(String.class);
        return new Member(id, JsonPath.read(result, "$.accessToken"));
    }

    private HttpRequest.Builder request(String query) {
        return HttpRequest.newBuilder(URI.create(baseUrl() + "/api/sse" + query))
            .timeout(WAIT).header(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    private Stream connect(Member member) throws IOException, InterruptedException {
        return connect(member, "");
    }

    private Stream connect(Member member, String query) throws IOException, InterruptedException {
        HttpRequest request = request(query).header(HttpHeaders.AUTHORIZATION, "Bearer " + member.token()).build();
        HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try {
            assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value());
            String type = response.headers().firstValue(HttpHeaders.CONTENT_TYPE).orElseThrow();
            assertThat(MediaType.parseMediaType(type).equalsTypeAndSubtype(MediaType.TEXT_EVENT_STREAM)).isTrue();
            return new Stream(response.body());
        } catch (AssertionError | RuntimeException error) {
            response.body().close();
            throw error;
        }
    }

    private record Member(UUID id, String token) {
    }

    private record Event(String name, String data) {
    }

    private static class Stream implements AutoCloseable {

        private final InputStream body;
        private final List<Long> signals = new CopyOnWriteArrayList<>();
        private final List<Event> events = new CopyOnWriteArrayList<>();

        Stream(InputStream body) {
            this.body = body;
            Thread reader = new Thread(this::read, "sse-test-reader");
            reader.setDaemon(true);
            reader.start();
        }

        private void read() {
            try (var reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
                String name = "";
                List<String> data = new ArrayList<>();
                String line;
                while ((line = reader.readLine()) != null) {
                    // 주석도 연결 유지 신호다. 이벤트는 빈 줄까지 도착해야 수신한 것으로 본다.
                    if (!line.isEmpty()) {
                        signals.add(System.nanoTime());
                    }
                    if (line.startsWith("event:")) {
                        name = line.substring(6).stripLeading();
                    } else if (line.startsWith("data:")) {
                        data.add(line.substring(5).stripLeading());
                    } else if (line.isEmpty()) {
                        if (!data.isEmpty()) {
                            events.add(new Event(name, String.join("\n", data)));
                        }
                        name = "";
                        data.clear();
                    }
                }
            } catch (IOException ignored) {
                // 클라이언트에서 본문을 닫으면 대기 중인 읽기가 중단된다.
            }
        }

        void awaitEvent(String name, String data) {
            await().atMost(WAIT).untilAsserted(() -> assertThat(events).contains(new Event(name, data)));
        }

        @Override
        public void close() throws IOException {
            body.close();
        }
    }
}
