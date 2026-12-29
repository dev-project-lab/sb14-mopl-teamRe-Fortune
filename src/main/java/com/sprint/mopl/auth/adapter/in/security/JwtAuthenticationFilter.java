package com.sprint.mopl.auth.adapter.in.security;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.dto.TokenSubject;
import com.sprint.mopl.auth.application.jwt.JwtTokenProvider;
import com.sprint.mopl.auth.domain.TokenType;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;

    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        String token = this.getJwtFromRequest(request);

        if (token != null) {
            try {
                Claims claims = jwtTokenProvider.getClaims(token);

                if (TokenType.ACCESS_TOKEN.name().equals(claims.get("tokenType", String.class))) {
                    // 신원 정보 생성
                    TokenSubject principal = new TokenSubject(
                        claims.getSubject(),
                        claims.get("role", String.class),
                        UUID.fromString(claims.get("userId", String.class))
                    );
                    // 인증 토큰 생성
                    Authentication authentication = new UsernamePasswordAuthenticationToken(
                        principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + principal.role()))
                    );
                    // 저장
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                    log.debug("[인증] 성공. userId: {}", principal.userId());
                }
            } catch (JwtException | IllegalArgumentException exception) {
                log.warn("[인증] 실패. token = {} / message : {}", token, exception.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
