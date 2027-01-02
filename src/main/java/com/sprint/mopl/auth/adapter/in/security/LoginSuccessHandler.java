package com.sprint.mopl.auth.adapter.in.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

import com.sprint.mopl.auth.adapter.in.web.RefreshTokenCookieManager;
import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.mapper.AuthMapper;
import com.sprint.mopl.auth.application.service.AuthFacade;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.user.application.dto.MoplUserDetails;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final RefreshTokenCookieManager refreshTokenCookie;
    private final CsrfTokenRepository csrfTokenRepository;
    private final AuthMapper authMapper;
    private final AuthFacade authFacade;
    private final ObjectMapper objectMapper;

    @Override
    public void onAuthenticationSuccess(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, Authentication authentication)
        throws IOException, ServletException {
        MoplUserDetails principal = (MoplUserDetails)authentication.getPrincipal();

        // 세션ID 발급
        UUID sessionId = UUID.randomUUID();
        TokenSubject tokenSubject = new TokenSubject(principal.userDto().email(), principal.userDto().role(), principal.userDto().id(), sessionId.toString());

        // 로그인
        TokenPair tokenPair = authFacade.signIn(tokenSubject);

        JwtDto body = authMapper.toDto(principal.userDto(), tokenPair.accessToken());

        ResponseCookie cookie = refreshTokenCookie.create(tokenPair.refreshToken());
        csrfTokenRepository.saveToken(csrfTokenRepository.generateToken(request), request, response);

        log.info("[Login - 성공] UserId: {}", principal.userDto().id());

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
