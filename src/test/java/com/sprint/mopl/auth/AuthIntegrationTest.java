package com.sprint.mopl.auth;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;

import com.sprint.mopl.auth.application.jwt.JwtProperties;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.service.UserFacade;
import com.sprint.mopl.user.application.service.UserService;

@SpringBootTest
@Transactional
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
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
        userService.updateLockStatus(user.id(), true);

        signIn(email, PASSWORD)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.exceptionName").value("LockedException"));
    }

    @Test
    @DisplayName("로그아웃하면 쿠키가 없어도 204를 응답하고 리프레시 토큰 쿠키를 만료시킨다")
    void signOutExpiresCookie() throws Exception {
        Cookie cookie = mockMvc.perform(post("/api/auth/sign-out"))
            .andExpect(status().isNoContent())
            .andReturn()
            .getResponse()
            .getCookie("REFRESH_TOKEN");

        assertThat(cookie).isNotNull();
        assertThat(cookie.getMaxAge()).isZero();
        assertThat(cookie.getPath()).isEqualTo("/api/auth");
    }

    private ResultActions signIn(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/sign-in")
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("username", username)
            .param("password", password));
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
}
