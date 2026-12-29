package com.sprint.mopl.auth.adapter.in.security;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.adapter.in.web.RefreshTokenCookieManager;

@Component
@RequiredArgsConstructor
public class LogoutHandlerImpl implements LogoutHandler {

    private final RefreshTokenCookieManager refreshTokenCookie;

    @Override
    public void logout(
        @NonNull HttpServletRequest request, HttpServletResponse response,
        @Nullable Authentication authentication
    ) {
        // TODO: 토큰 인증 구현 시 auth_session 제거하는 로직 구현 예정
        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.expire().toString());

    }

}
