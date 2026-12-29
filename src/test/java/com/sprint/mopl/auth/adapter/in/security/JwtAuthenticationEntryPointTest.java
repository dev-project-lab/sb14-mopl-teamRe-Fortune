package com.sprint.mopl.auth.adapter.in.security;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import com.jayway.jsonpath.JsonPath;

import tools.jackson.databind.json.JsonMapper;

class JwtAuthenticationEntryPointTest {

    @Test
    @DisplayName("인증이 필요한 요청에는 401 과 에러 본문을 응답한다")
    void respondsUnauthorized() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new JwtAuthenticationEntryPoint(JsonMapper.builder().build()).commence(
            new MockHttpServletRequest(), response, new InsufficientAuthenticationException("인증 없음"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat((String)JsonPath.read(response.getContentAsString(), "$.exceptionName"))
            .isEqualTo("InsufficientAuthenticationException");
    }
}
