package com.sprint.mopl.auth.application.jwt;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.dto.TokenSubject;
import com.sprint.mopl.auth.domain.TokenType;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(JwtProperties.class)
public class JwtTokenProvider {
    private final JwtProperties jwtProperties;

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

    // jwt 토큰 생성
    private String generateToken(TokenSubject tokenSubject, long expirationMs, String tokenType) {
        Date now = new Date();
        return Jwts.builder()
            .subject(tokenSubject.email())
            .claim("role", tokenSubject.role())
            .claim("userId", tokenSubject.userId())
            .claim("tokenType", tokenType)
            .issuedAt(now)
            .expiration(new Date(now.getTime() + expirationMs))
            .signWith(this.getSigningKey())
            .compact();
    }

    // secretKey 생성 메서드
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

}
