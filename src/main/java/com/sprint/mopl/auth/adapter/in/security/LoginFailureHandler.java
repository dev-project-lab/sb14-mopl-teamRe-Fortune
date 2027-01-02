package com.sprint.mopl.auth.adapter.in.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.jspecify.annotations.NonNull;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import com.sprint.mopl.common.exception.ErrorResponse;

@Component
@RequiredArgsConstructor
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationFailure(
        @NonNull HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException exception
    ) throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        ErrorResponse body = ErrorResponse.builder()
            .timestamp(Instant.now())
            .exceptionName(exception.getClass().getSimpleName())
            .message(this.getErrorMessage(exception))
            .details(null)
            .build();

        objectMapper.writeValue(response.getWriter(), body);

    }

    private String getErrorMessage(AuthenticationException exception) {
        String message;
        if (exception instanceof LockedException) {
            message = "계정이 잠겼습니다. 관리자에게 문의해주세요.";
        } else if (exception instanceof BadCredentialsException) {
            message = "이메일 또는 비밀번호가 올바르지 않습니다.";
        } else {
            message = "로그인에 실패했습니다.";
        }

        return message;
    }
}
