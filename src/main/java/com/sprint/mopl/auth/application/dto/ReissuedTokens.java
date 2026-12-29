package com.sprint.mopl.auth.application.dto;

import java.util.UUID;

public record ReissuedTokens(
    UUID userId, TokenPair tokenPair
) {
}
