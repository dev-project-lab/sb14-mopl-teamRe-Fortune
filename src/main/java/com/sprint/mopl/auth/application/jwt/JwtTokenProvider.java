package com.sprint.mopl.auth.application.jwt;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.domain.TokenType;
import com.sprint.mopl.common.dto.TokenSubject;

@Slf4j
@Component
@EnableConfigurationProperties(JwtProperties.class)
public class JwtTokenProvider {
    private final JwtProperties jwtProperties;

    private final SecretKey secretKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(TokenSubject tokenSubject) {
        log.info("[CreateToken] - Start to Create AccessToken]");
        String token = this.generateToken(tokenSubject, jwtProperties.accessExpirationMs(), TokenType.ACCESS_TOKEN.name());
        log.info("[CreateToken] - Complete to Create AccessToken]");
        return token;
    }

    public String generateRefreshToken(TokenSubject tokenSubject) {
        log.info("[CreateToken] - Start to Create RefreshToken]");
        String token = this.generateToken(tokenSubject, jwtProperties.refreshExpirationMs(), TokenType.REFRESH_TOKEN.name());
        log.info("[CreateToken] - Complete to Create RefreshToken]");
        return token;
    }

    // JWT 서명 검증 및 Claims 추출
    public Claims getClaims(String token) {
        log.info("[JWT 검증] 토큰 서명 검증 및 Claims 추출 시작");
        return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    // jwt 토큰 생성
    private String generateToken(TokenSubject tokenSubject, long expirationMs, String tokenType) {
        Date now = new Date();
        return Jwts.builder()
            .subject(tokenSubject.email())
            .id(UUID.randomUUID().toString())
            .claim("role", tokenSubject.role())
            .claim("userId", tokenSubject.userId())
            .claim("tokenType", tokenType)
            .claim("sessionId", tokenSubject.sessionId())
            .issuedAt(now)
            .expiration(new Date(now.getTime() + expirationMs))
            .signWith(secretKey)
            .compact();
    }
}
