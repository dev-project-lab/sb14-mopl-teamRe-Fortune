package com.sprint.mopl.auth.adapter.in.security;

import java.io.IOException;

import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

import com.sprint.mopl.auth.adapter.in.web.RefreshTokenCookieManager;
import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.TokenSubject;
import com.sprint.mopl.auth.application.jwt.JwtTokenProvider;
import com.sprint.mopl.user.application.dto.MoplUserDetails;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenCookieManager refreshTokenCookie;
    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationSuccess(@NonNull HttpServletRequest request, HttpServletResponse response, Authentication authentication)
        throws IOException, ServletException {
        MoplUserDetails principal = (MoplUserDetails)authentication.getPrincipal();
        log.info("[Login] - Success. UserId: {}", principal.userDto().id());

        TokenSubject tokenSubject = new TokenSubject(principal.userDto().email(), principal.userDto().role(), principal.userDto().id());
        String accessToken = jwtTokenProvider.generateAccessToken(tokenSubject);
        String refreshToken = jwtTokenProvider.generateRefreshToken(tokenSubject);

        JwtDto body = new JwtDto(principal.userDto(), accessToken);

        response.setHeader("authorization", accessToken);

        ResponseCookie cookie = refreshTokenCookie.create(refreshToken);

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
