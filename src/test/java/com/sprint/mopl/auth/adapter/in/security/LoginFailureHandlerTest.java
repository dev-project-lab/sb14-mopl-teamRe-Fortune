package com.sprint.mopl.auth.adapter.in.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;

import com.jayway.jsonpath.JsonPath;

import tools.jackson.databind.json.JsonMapper;

class LoginFailureHandlerTest {

    private final LoginFailureHandler handler = new LoginFailureHandler(JsonMapper.builder().build());

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "BadCredentialsException | 이메일 또는 비밀번호가 올바르지 않습니다.",
        "LockedException         | 계정이 잠겼습니다. 관리자에게 문의해주세요.",
        "DisabledException       | 로그인에 실패했습니다."
    })
    @DisplayName("실패 원인마다 401과 정해진 메시지를 응답한다")
    void respondsUnauthorized(String type, String message) throws Exception {
        AuthenticationException exception = switch (type) {
            case "BadCredentialsException" -> new BadCredentialsException("internal");
            case "LockedException" -> new LockedException("internal");
            default -> new DisabledException("internal");
        };
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(new MockHttpServletRequest(), response, exception);

        String body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(JsonPath.<String>read(body, "$.exceptionName")).isEqualTo(type);
        assertThat(JsonPath.<String>read(body, "$.message")).isEqualTo(message);
        assertThat(body).doesNotContain("internal");
    }
}
