package com.sprint.mopl.auth;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;

import com.sprint.mopl.auth.adapter.out.persistence.AuthSessionJpaRepository;
import com.sprint.mopl.auth.application.jwt.JwtProperties;
import com.sprint.mopl.auth.domain.AuthSession;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.dto.UserLockedUpdateCommand;
import com.sprint.mopl.user.application.service.UserFacade;
import com.sprint.mopl.user.application.service.UserService;

@SpringBootTest
@Transactional
@AutoConfigureMockMvc
@Import({PostgresTestConfig.class, AuthIntegrationTest.PrincipalController.class})
class AuthIntegrationTest {

    private static final String PASSWORD = "password1";

    private final String email = UUID.randomUUID() + "@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserFacade userFacade;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private AuthSessionJpaRepository authSessionRepository;

    private UserDto user;

    @BeforeEach
    void signup() {
        user = userFacade.signup(new UserCreateCommand("회원", email, PASSWORD));
    }

    @Test
    @DisplayName("로그인하면 회원 정보와 액세스 토큰을 응답하고 리프레시 토큰은 HttpOnly 쿠키로 준다")
    void signInIssuesTokens() throws Exception {
        var response = signIn(email, PASSWORD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.userDto.id").value(user.id().toString()))
            .andExpect(jsonPath("$.userDto.email").value(email))
            .andExpect(jsonPath("$.userDto.passwordHash").doesNotExist())
            .andReturn()
            .getResponse();

        Cookie cookie = response.getCookie("REFRESH_TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
        assertThat(cookie.getMaxAge())
            .isEqualTo((int)Duration.ofMillis(jwtProperties.refreshExpirationMs()).toSeconds());

        Claims access = parse(JsonPath.read(response.getContentAsString(), "$.accessToken"));
        Claims refresh = parse(cookie.getValue());
        assertToken(access, "ACCESS_TOKEN", jwtProperties.accessExpirationMs());
        assertToken(refresh, "REFRESH_TOKEN", jwtProperties.refreshExpirationMs());
    }

    @Test
    @DisplayName("비밀번호가 틀리면 401을 응답하고 쿠키를 주지 않는다")
    void wrongPasswordFails() throws Exception {
        var response = signIn(email, "wrong-password1")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.exceptionName").value("BadCredentialsException"))
            .andReturn()
            .getResponse();

        assertThat(response.getCookie("REFRESH_TOKEN")).isNull();
    }

    @Test
    @DisplayName("없는 이메일은 비밀번호가 틀린 것과 구분할 수 없게 401을 응답한다")
    void unknownEmailLooksLikeWrongPassword() throws Exception {
        signIn(UUID.randomUUID() + "@example.com", PASSWORD)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.exceptionName").value("BadCredentialsException"))
            .andExpect(jsonPath("$.message").value("이메일 또는 비밀번호가 올바르지 않습니다."));
    }

    @Test
    @DisplayName("잠긴 회원이 로그인하면 401을 응답한다")
    void lockedUserFails() throws Exception {
        userService.changeUserLocked(new UserLockedUpdateCommand(UUID.randomUUID(), user.id(), true));

        signIn(email, PASSWORD)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.exceptionName").value("LockedException"));
    }

    @Test
    @DisplayName("로그아웃하면 쿠키가 없어도 204를 응답하고 리프레시 토큰 쿠키를 만료시킨다")
    void signOutExpiresCookie() throws Exception {
        Cookie cookie = mockMvc.perform(post("/api/auth/sign-out").with(csrf()))
            .andExpect(status().isNoContent())
            .andReturn()
            .getResponse()
            .getCookie("REFRESH_TOKEN");

        assertThat(cookie).isNotNull();
        assertThat(cookie.getMaxAge()).isZero();
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
    }

    @Test
    @DisplayName("로그인하면 토큰의 세션 ID 와 리프레시 토큰 해시를 저장한다")
    void signInStoresSession() throws Exception {
        var response = signIn(email, PASSWORD).andReturn().getResponse();
        String refreshToken = response.getCookie("REFRESH_TOKEN").getValue();

        AuthSession session = authSessionRepository.findByUserId(user.id()).orElseThrow();
        assertThat(session.getSessionId()).isEqualTo(parse(refreshToken).get("sessionId", String.class));
        assertThat(session.getSessionId())
            .isEqualTo(parse(accessTokenOf(response)).get("sessionId", String.class));
        assertThat(session.getRefreshTokenHash()).hasSize(64).isNotEqualTo(refreshToken);
        assertThat(session.getExpiresAt()).isEqualTo(parse(refreshToken).getExpiration().toInstant());
    }

    @Test
    @DisplayName("다시 로그인하면 세션 행은 하나로 유지되고 이전 액세스 토큰은 인증되지 않는다")
    void secondSignInReplacesSession() throws Exception {
        String first = accessTokenOf(signIn(email, PASSWORD).andReturn().getResponse());
        AuthSession session = authSessionRepository.findByUserId(user.id()).orElseThrow();
        String firstSessionId = session.getSessionId();

        String second = accessTokenOf(signIn(email, PASSWORD).andReturn().getResponse());

        AuthSession renewed = authSessionRepository.findByUserId(user.id()).orElseThrow();
        assertThat(renewed.getId()).isEqualTo(session.getId());
        assertThat(renewed.getSessionId()).isNotEqualTo(firstSessionId);
        callWith(first).andExpect(status().isUnauthorized());
        callWith(second).andExpect(content().string(user.id().toString()));
    }

    @Test
    @DisplayName("리프레시 토큰이나 변조한 토큰으로는 인증되지 않는다")
    void invalidTokensAreNotAuthenticated() throws Exception {
        var response = signIn(email, PASSWORD).andReturn().getResponse();

        callWith(response.getCookie("REFRESH_TOKEN").getValue()).andExpect(status().isUnauthorized());
        StringBuilder tampered = new StringBuilder(accessTokenOf(response));
        int signatureStart = tampered.lastIndexOf(".") + 1;
        tampered.setCharAt(signatureStart, tampered.charAt(signatureStart) == 'A' ? 'B' : 'A');
        callWith(tampered.toString()).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("로그아웃하면 세션을 삭제하고 그 액세스 토큰은 더 이상 인증되지 않는다")
    void signOutDeletesSession() throws Exception {
        var response = signIn(email, PASSWORD).andReturn().getResponse();

        signOut(response.getCookie("REFRESH_TOKEN"));

        assertThat(authSessionRepository.findByUserId(user.id())).isEmpty();
        callWith(accessTokenOf(response)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("이전 기기에서 로그아웃해도 새로 로그인한 세션은 유지된다")
    void signOutFromReplacedDeviceKeepsNewSession() throws Exception {
        var first = signIn(email, PASSWORD).andReturn().getResponse();
        var second = signIn(email, PASSWORD).andReturn().getResponse();

        signOut(first.getCookie("REFRESH_TOKEN"));

        assertThat(authSessionRepository.findByUserId(user.id())).isPresent();
        callWith(accessTokenOf(second)).andExpect(content().string(user.id().toString()));
    }

    @Test
    @DisplayName("리프레시 토큰 쿠키로 재발급하면 새 토큰을 주고 세션의 해시를 바꾼다")
    void refreshIssuesNewTokens() throws Exception {
        Cookie old = signIn(email, PASSWORD).andReturn().getResponse().getCookie("REFRESH_TOKEN");
        AuthSession session = authSessionRepository.findByUserId(user.id()).orElseThrow();
        String sessionId = session.getSessionId();
        String oldHash = session.getRefreshTokenHash();

        var response = refresh(old)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.userDto.id").value(user.id().toString()))
            .andReturn()
            .getResponse();

        Cookie renewed = response.getCookie("REFRESH_TOKEN");
        assertThat(renewed.getValue()).isNotEqualTo(old.getValue());
        assertThat(renewed.isHttpOnly()).isTrue();
        assertThat(renewed.getPath()).isEqualTo("/api/auth");
        AuthSession after = authSessionRepository.findByUserId(user.id()).orElseThrow();
        assertThat(after.getSessionId()).isEqualTo(sessionId);
        assertThat(after.getRefreshTokenHash()).isNotEqualTo(oldHash);
        callWith(accessTokenOf(response)).andExpect(content().string(user.id().toString()));
    }

    @Test
    @DisplayName("한 번 사용한 리프레시 토큰으로는 다시 재발급할 수 없고 새 토큰으로는 할 수 있다")
    void usedRefreshTokenIsRejected() throws Exception {
        Cookie old = signIn(email, PASSWORD).andReturn().getResponse().getCookie("REFRESH_TOKEN");
        Cookie renewed = refresh(old).andReturn().getResponse().getCookie("REFRESH_TOKEN");

        refresh(old)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.exceptionName").value("INVALID_REFRESH_TOKEN"));
        refresh(renewed).andExpect(status().isOk());
    }

    @Test
    @DisplayName("다른 곳에서 다시 로그인하면 이전 리프레시 토큰은 거절하고 새 세션은 유지한다")
    void replacedRefreshTokenIsRejected() throws Exception {
        Cookie first = signIn(email, PASSWORD).andReturn().getResponse().getCookie("REFRESH_TOKEN");
        Cookie second = signIn(email, PASSWORD).andReturn().getResponse().getCookie("REFRESH_TOKEN");

        refresh(first)
            .andExpect(status().isUnauthorized())
            .andExpect(cookie().maxAge("REFRESH_TOKEN", 0));
        refresh(second).andExpect(status().isOk());
    }

    @Test
    @DisplayName("로그아웃한 리프레시 토큰으로는 재발급할 수 없다")
    void signedOutRefreshTokenIsRejected() throws Exception {
        Cookie cookie = signIn(email, PASSWORD).andReturn().getResponse().getCookie("REFRESH_TOKEN");
        signOut(cookie);

        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("리프레시 토큰 쿠키가 없으면 400을 응답한다")
    void refreshWithoutCookie() throws Exception {
        mockMvc.perform(post("/api/auth/refresh").with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.exceptionName").value("REFRESH_TOKEN_MISSING"))
            .andExpect(cookie().maxAge("REFRESH_TOKEN", 0));
    }

    private ResultActions refresh(Cookie refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").cookie(refreshToken).with(csrf()));
    }

    private void signOut(Cookie refreshToken) throws Exception {
        mockMvc.perform(post("/api/auth/sign-out").cookie(refreshToken).with(csrf()))
            .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("토큰 없이 로그인이 필요한 API 를 부르면 401을 응답한다")
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/test/principal")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /api/users",
        "PATCH, /api/users/00000000-0000-0000-0000-000000000000/role",
        "PATCH, /api/users/00000000-0000-0000-0000-000000000000/locked",
        "POST, /api/contents",
        "PATCH, /api/contents/00000000-0000-0000-0000-000000000000",
        "DELETE, /api/contents/00000000-0000-0000-0000-000000000000"
    })
    @DisplayName("일반 회원이 관리자 API 를 부르면 403을 응답한다")
    void userCannotCallAdminApi(String method, String path) throws Exception {
        String token = accessTokenOf(signIn(email, PASSWORD).andReturn().getResponse());

        mockMvc.perform(request(HttpMethod.valueOf(method), path)
                .header("Authorization", "Bearer " + token)
                .with(csrf()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.exceptionName").value("AuthorizationDeniedException"))
            .andExpect(jsonPath("$.message").value("접근 권한이 없습니다."));
    }

    @Test
    @DisplayName("일반 회원도 콘텐츠는 조회할 수 있다")
    void userCanReadContent() throws Exception {
        String token = accessTokenOf(signIn(email, PASSWORD).andReturn().getResponse());

        mockMvc.perform(get("/api/contents/{id}", UUID.randomUUID()).header("Authorization", "Bearer " + token))
            .andExpect(status().isNotFound());
    }

    private String accessTokenOf(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(response.getContentAsString(), "$.accessToken");
    }

    private ResultActions callWith(String token) throws Exception {
        return mockMvc.perform(get("/test/principal").header("Authorization", "Bearer " + token));
    }

    private ResultActions signIn(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/sign-in")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("username", username)
            .param("password", password)
            .with(csrf()));
    }

    private Claims parse(String token) {
        return Jwts.parser()
            .verifyWith(Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8)))
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private void assertToken(Claims claims, String tokenType, long expirationMs) {
        assertThat(claims.getSubject()).isEqualTo(email);
        assertThat(claims.get("userId", String.class)).isEqualTo(user.id().toString());
        assertThat(claims.get("tokenType", String.class)).isEqualTo(tokenType);
        assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(expirationMs);
    }

    // 필터가 SecurityContext 에 담은 신원을 확인하는 테스트 전용 API
    @RestController
    static class PrincipalController {

        @GetMapping("/test/principal")
        String principal(@AuthenticationPrincipal TokenSubject subject) {
            return subject.userId().toString();
        }
    }
}
