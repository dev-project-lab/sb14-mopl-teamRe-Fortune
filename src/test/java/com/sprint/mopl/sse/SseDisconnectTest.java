package com.sprint.mopl.sse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.tomcat.autoconfigure.servlet.TomcatServletWebServerAutoConfiguration;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletAutoConfiguration;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.sprint.mopl.common.exception.GlobalExceptionHandler;
import com.sprint.mopl.sse.adapter.out.InMemorySseEmitterStore;
import com.sprint.mopl.sse.application.port.out.SseEmitterStore;
import com.sprint.mopl.sse.application.service.SseService;

/**
 * 연결이 끊긴 것은 Tomcat 이 다른 스레드에서 알려 주므로, MockMvc 대신 실제 Tomcat 을 띄워 확인한다. DB 는 쓰지 않는다.
 */
@SpringBootTest(classes = SseDisconnectTest.App.class, webEnvironment = WebEnvironment.RANDOM_PORT)
class SseDisconnectTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @LocalServerPort
    private int port;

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
    @DisplayName("탭을 닫아 끊긴 연결은 저장소에서 지우고 [심각] 로그를 남기지 않는다")
    void disconnectedTab() throws Exception {
        openAndCloseTab();

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            sseService.sendHeartbeat(); // 끊긴 연결은 보내 봐야 안다
            assertThat(store.findAll(USER_ID)).isEmpty();
        });

        // Tomcat 이 알린 예외가 공통 예외 처리까지 올 때까지 기다린다
        await().atMost(Duration.ofSeconds(10)).until(() -> !logs.list.isEmpty());
        assertThat(logs.list).extracting(ILoggingEvent::getLevel).containsOnly(Level.DEBUG);
    }

    @Test
    @DisplayName("JSON으로 바꿀 수 없는 내용을 보내다 실패하면 응답도 끝내서 화면이 바로 다시 연결하게 한다")
    void closeWhenDataCannotBeConverted() throws Exception {
        try (Socket tab = new Socket("localhost", port)) {
            BufferedReader response = openTab(tab);

            sseService.send(USER_ID, "notifications", new Unconvertible());

            assertThat(store.findAll(USER_ID)).isEmpty();
            assertThat(response.lines()).contains(":connected"); // 끝까지 읽는다. 응답이 끝나지 않으면 5초 뒤 예외가 난다
        }
    }

    @Test
    @DisplayName("다른 알 수 없는 오류는 그대로 500을 응답하고 [심각] 로그를 남긴다")
    void otherErrors() throws Exception {
        HttpURLConnection connection =
            (HttpURLConnection) URI.create("http://localhost:" + port + "/test/error").toURL().openConnection();

        assertThat(connection.getResponseCode()).isEqualTo(500);
        assertThat(logs.list).singleElement().satisfies(log -> {
            assertThat(log.getLevel()).isEqualTo(Level.ERROR);
            assertThat(log.getMessage()).isEqualTo("[심각]");
        });
    }

    private void openAndCloseTab() throws IOException {
        try (Socket tab = new Socket("localhost", port)) {
            openTab(tab);
            tab.setSoLinger(true, 0); // 닫는 순간 서버와의 연결을 바로 끊는다
        }
    }

    private BufferedReader openTab(Socket tab) throws IOException {
        tab.getOutputStream().write(("GET /test/sse HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
        tab.setSoTimeout(5000); // 연결하자마자 200 이 와야 한다. 30초 신호를 기다리지 않는다
        BufferedReader response =
            new BufferedReader(new InputStreamReader(tab.getInputStream(), StandardCharsets.UTF_8));
        assertThat(response.readLine()).contains("200");
        return response;
    }

    static class Unconvertible {

        public String getTitle() {
            throw new UnsupportedOperationException("cannot convert");
        }
    }

    @ImportAutoConfiguration({
        TomcatServletWebServerAutoConfiguration.class, DispatcherServletAutoConfiguration.class,
        WebMvcAutoConfiguration.class, HttpMessageConvertersAutoConfiguration.class, JacksonAutoConfiguration.class
    })
    @Import({SseService.class, InMemorySseEmitterStore.class, GlobalExceptionHandler.class, TestController.class})
    static class App {
    }

    // 로그인 없이 연결만 확인하려고 테스트용 주소로 연다
    @RestController
    static class TestController {

        private final SseService sseService;

        TestController(SseService sseService) {
            this.sseService = sseService;
        }

        @GetMapping("/test/sse")
        SseEmitter connect() {
            return sseService.connect(USER_ID);
        }

        @GetMapping("/test/error")
        void error() {
            throw new UnsupportedOperationException("unexpected");
        }
    }
}
