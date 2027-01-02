package com.sprint.mopl.auth.adapter.in.security;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.adapter.in.web.RefreshTokenCookieManager;
import com.sprint.mopl.auth.application.service.AuthFacade;
import com.sprint.mopl.auth.domain.TokenType;

@Component
@RequiredArgsConstructor
public class LogoutHandlerImpl implements LogoutHandler {

    private final RefreshTokenCookieManager refreshTokenCookie;
    private final AuthFacade authFacade;

    @Override
    public void logout(
        @NonNull HttpServletRequest request, HttpServletResponse response,
        @Nullable Authentication authentication
    ) {

        response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.expire().toString());

        Cookie cookie = WebUtils.getCookie(request, TokenType.REFRESH_TOKEN.name());
        if (cookie != null && StringUtils.hasText(cookie.getValue())) {
            authFacade.signOut(cookie.getValue());
        }
    }
}
