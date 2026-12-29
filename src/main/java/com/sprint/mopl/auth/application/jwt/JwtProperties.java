package com.sprint.mopl.auth.application.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mopl.jwt")
public record JwtProperties(
    String secret,
    long accessExpirationMs,
    long refreshExpirationMs
) {
}
