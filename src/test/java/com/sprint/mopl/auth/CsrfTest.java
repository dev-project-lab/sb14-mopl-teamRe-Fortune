package com.sprint.mopl.auth;

import static org.assertj.core.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.jayway.jsonpath.JsonPath;

import com.sprint.mopl.config.PostgresTestConfig;

// spring-security-test 의 csrf() 는 검사를 대신 통과시키므로, 실제 서버에 쿠키와 헤더를 직접 보낸다
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfig.class)
class CsrfTest {

    private static final String PASSWORD = "password1";

    private final String email = UUID.randomUUID() + "@example.com";

    // 브라우저처럼 응답의 쿠키를 보관한다
    private final Map<String, String> cookies = new HashMap<>();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void deleteUser() {
        jdbcTemplate.update("delete from auth_sessions where user_id in (select id from users where email = ?)", email);
        jdbcTemplate.update("delete from users where email = ?", email);
    }

    @Test
    @DisplayName("CSRF 토큰을 요청하면 204와 XSRF-TOKEN 쿠키를 받는다")
    void issuesCsrfToken() {
        ResponseEntity<String> response = send(HttpMethod.GET, "/api/auth/csrf-token", null, null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(cookies.get("XSRF-TOKEN")).isNotBlank();
    }

    @ParameterizedTest
    @CsvSource({
        "POST, /api/users",
        "PATCH, /api/users/00000000-0000-0000-0000-000000000000/locked",
        "DELETE, /api/contents/00000000-0000-0000-0000-000000000000"
    })
    @DisplayName("X-XSRF-TOKEN 헤더 없이 POST, PATCH, DELETE 를 부르면 403을 응답한다")
    void rejectsRequestWithoutHeader(String method, String path) {
        send(HttpMethod.GET, "/api/auth/csrf-token", null, null, null);

        ResponseEntity<String> response = send(HttpMethod.valueOf(method), path, null, null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).contains("CsrfTokenException");
    }

    @Test
    @DisplayName("헤더 값이 쿠키와 다르면 403을 응답한다")
    void rejectsMismatchedHeader() {
        send(HttpMethod.GET, "/api/auth/csrf-token", null, null, null);

        ResponseEntity<String> response = send(HttpMethod.POST, "/api/users", "wrong-token", null, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).contains("CsrfTokenException");
    }

    @Test
    @DisplayName("헤더 값이 쿠키와 같으면 가입, 로그인, 로그아웃이 처리되고 GET 은 헤더 없이 처리된다")
    void processesRequestsWithMatchingHeader() {
        send(HttpMethod.GET, "/api/auth/csrf-token", null, null, null);

        ResponseEntity<String> signUp = send(HttpMethod.POST, "/api/users", cookies.get("XSRF-TOKEN"),
            MediaType.APPLICATION_JSON,
            Map.of("name", "회원", "email", email, "password", PASSWORD));
        assertThat(signUp.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("username", email);
        form.add("password", PASSWORD);
        ResponseEntity<String> signIn = send(HttpMethod.POST, "/api/auth/sign-in", cookies.get("XSRF-TOKEN"),
            MediaType.APPLICATION_FORM_URLENCODED, form);
        assertThat(signIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        String accessToken = JsonPath.read(signIn.getBody(), "$.accessToken");

        ResponseEntity<String> get = client()
            .get()
            .uri("/api/contents/{id}", UUID.randomUUID())
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
            .exchange((request, response) ->
                ResponseEntity.status(response.getStatusCode()).<String>build());
        assertThat(get.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // 로그인하면 토큰이 바뀔 수 있으므로 지금 쿠키 값을 보낸다
        ResponseEntity<String> signOut = send(HttpMethod.POST, "/api/auth/sign-out", cookies.get("XSRF-TOKEN"),
            null, null);
        assertThat(signOut.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    @DisplayName("XSRF-TOKEN 은 로그인하면 바뀌고, 로그인한 뒤의 요청에서는 바뀌지 않는다")
    void rotatesTokenOnlyOnSignIn() {
        send(HttpMethod.GET, "/api/auth/csrf-token", null, null, null);
        send(HttpMethod.POST, "/api/users", cookies.get("XSRF-TOKEN"), MediaType.APPLICATION_JSON,
            Map.of("name", "회원", "email", email, "password", PASSWORD));
        String tokenBeforeSignIn = cookies.get("XSRF-TOKEN");

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("username", email);
        form.add("password", PASSWORD);
        ResponseEntity<String> signIn = send(HttpMethod.POST, "/api/auth/sign-in", tokenBeforeSignIn,
            MediaType.APPLICATION_FORM_URLENCODED, form);

        assertThat(signIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cookies.get("XSRF-TOKEN")).isNotBlank().isNotEqualTo(tokenBeforeSignIn);

        String accessToken = JsonPath.read(signIn.getBody(), "$.accessToken");
        ResponseEntity<Void> get = client()
            .get()
            .uri("/api/contents/{id}", UUID.randomUUID())
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
            .header(HttpHeaders.COOKIE, "XSRF-TOKEN=" + cookies.get("XSRF-TOKEN"))
            .exchange((request, response) -> ResponseEntity.status(response.getStatusCode())
                .headers(response.getHeaders())
                .build());

        // 404는 인증을 통과했다는 뜻이다
        assertThat(get.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(get.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE))
            .noneMatch(cookie -> cookie.startsWith("XSRF-TOKEN="));
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }

    private ResponseEntity<String> send(
        HttpMethod method, String path, String csrfHeader, MediaType contentType, Object body
    ) {
        RestClient.RequestBodySpec spec = client().method(method).uri(path);
        if (!cookies.isEmpty()) {
            spec.header(HttpHeaders.COOKIE, cookies.entrySet().stream()
                .map(cookie -> cookie.getKey() + "=" + cookie.getValue())
                .collect(Collectors.joining("; ")));
        }
        if (csrfHeader != null) {
            spec.header("X-XSRF-TOKEN", csrfHeader);
        }
        if (contentType != null) {
            spec.contentType(contentType);
        }
        if (body != null) {
            spec.body(body);
        }

        return spec.exchange((request, response) -> {
            response.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE).forEach(this::store);
            return ResponseEntity.status(response.getStatusCode())
                .body(new String(response.getBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        });
    }

    private void store(String setCookie) {
        String[] pair = setCookie.split(";", 2)[0].split("=", 2);
        if (pair.length < 2 || pair[1].isEmpty()) {
            cookies.remove(pair[0]);
            return;
        }
        cookies.put(pair[0], pair[1]);
    }
}
