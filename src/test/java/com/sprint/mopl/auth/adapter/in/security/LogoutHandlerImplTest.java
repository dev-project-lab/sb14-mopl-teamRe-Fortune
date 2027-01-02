package com.sprint.mopl.auth.adapter.in.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.http.Cookie;

import com.sprint.mopl.auth.adapter.in.web.RefreshTokenCookieManager;
import com.sprint.mopl.auth.application.jwt.JwtProperties;
import com.sprint.mopl.auth.application.service.AuthFacade;

@ExtendWith(MockitoExtension.class)
class LogoutHandlerImplTest {

    @Mock
    private AuthFacade authFacade;

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private void logout() {
        RefreshTokenCookieManager cookieManager = new RefreshTokenCookieManager(
            new JwtProperties("test-secret-key-that-is-at-least-32-bytes", 60_000, 120_000));

        new LogoutHandlerImpl(cookieManager, authFacade).logout(request, response, null);
    }

    @Test
    @DisplayName("리프레시 토큰 쿠키가 있으면 그 토큰으로 로그아웃하고 쿠키를 만료시킨다")
    void signsOutWithCookie() {
        request.setCookies(new Cookie("REFRESH_TOKEN", "refresh-token"));

        logout();

        then(authFacade).should().signOut("refresh-token");
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).contains("REFRESH_TOKEN=", "Max-Age=0");
    }

    @Test
    @DisplayName("쿠키가 없으면 세션은 건드리지 않고 쿠키만 만료시킨다")
    void withoutCookie() {
        logout();

        then(authFacade).shouldHaveNoInteractions();
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");
    }

    @Test
    @DisplayName("쿠키 값이 비어 있으면 세션은 건드리지 않는다")
    void blankCookie() {
        request.setCookies(new Cookie("REFRESH_TOKEN", " "));

        logout();

        then(authFacade).shouldHaveNoInteractions();
    }
}
