package com.sprint.mopl.auth.adapter.in.web;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.ReissueResult;
import com.sprint.mopl.auth.application.service.AuthFacade;
import com.sprint.mopl.common.exception.MoplException;

/**
 * 인증 API 컨트롤러. AuthFacade 에만 의존한다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController implements AuthApi {

    private final AuthFacade authFacade;
    private final RefreshTokenCookieManager refreshTokenCookie;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @PostMapping("/refresh")
    public JwtDto reissueToken(
        @CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken,
        HttpServletResponse response
    ) {
        try {
            ReissueResult result = authFacade.reissueToken(refreshToken);
            response.addHeader(HttpHeaders.SET_COOKIE,
                refreshTokenCookie.create(result.refreshToken()).toString());
            return result.jwtDto();
        } catch (MoplException exception) {
            response.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.expire().toString());
            throw exception;
        }
    }

    @GetMapping("/csrf-token")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void getCsrfToken() {
        // 토큰 쿠키(XSRF-TOKEN)는 CsrfFilter가 내려준다
    }

}
