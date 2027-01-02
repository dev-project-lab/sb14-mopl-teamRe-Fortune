package com.sprint.mopl.sse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import com.jayway.jsonpath.JsonPath;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.sprint.mopl.common.exception.GlobalExceptionHandler;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.sse.application.port.out.SseEmitterStore;
import com.sprint.mopl.sse.application.service.SseService;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.service.UserFacade;

/**
 * 끊긴 연결은 Tomcat 이 요청을 다시 넘겨서 알린다. 이때 Security 도 다시 지나가므로 앱 전체를 띄워 확인한다.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfig.class)
class SseSecurityDisconnectTest {

    private static final String PASSWORD = "password1";

    @LocalServerPort
    private int port;

    @Autowired
    private UserFacade userFacade;

    @Autowired
    private SseService sseService;

    @Autowired
    private SseEmitterStore store;

    private final Logger logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final Level originalLevel = logger.getLevel();
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();

    @BeforeEach
    void startCapture() {
        logger.setLevel(Level.DEBUG);
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void stopCapture() {
        logger.detachAppender(logs);
        logger.setLevel(originalLevel);
    }

    @Test
    @DisplayName("로그인한 회원의 연결이 끊기면 Security가 막지 않고 공통 예외 처리까지 온다")
    void disconnectPassesSecurity() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        UUID userId = userFacade.signup(new UserCreateCommand("회원", email, PASSWORD)).id();

        openAndCloseTab(signIn(email));

        // 끊긴 연결은 보내 봐야 안다
        await().pollInterval(Duration.ofMillis(300)).atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            sseService.sendHeartbeat();
            assertThat(store.findAll(userId)).isEmpty();
        });
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
            assertThat(logs.list).extracting(ILoggingEvent::getLevel).containsExactly(Level.DEBUG));
    }

    private String signIn(String email) throws Exception {
        String form = "username=" + URLEncoder.encode(email, StandardCharsets.UTF_8) + "&password=" + PASSWORD;
        String csrfToken = UUID.randomUUID().toString(); // 쿠키와 헤더의 값이 같으면 CSRF 검사를 통과한다
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/sign-in"))
            .header("Cookie", "XSRF-TOKEN=" + csrfToken)
            .header("X-XSRF-TOKEN", csrfToken)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();
        String body = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString()).body();
        return JsonPath.read(body, "$.accessToken");
    }

    private void openAndCloseTab(String token) throws Exception {
        try (Socket tab = new Socket("localhost", port)) {
            tab.setSoTimeout(5000);
            tab.getOutputStream().write(("GET /api/sse HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer " + token
                + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            String status = new BufferedReader(new InputStreamReader(tab.getInputStream(), StandardCharsets.UTF_8))
                .readLine();
            assertThat(status).contains("200");
            tab.setSoLinger(true, 0); // 닫는 순간 서버와의 연결을 바로 끊는다
        }
    }
}
