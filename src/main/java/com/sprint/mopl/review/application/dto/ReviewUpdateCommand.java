package com.sprint.mopl.review.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ReviewUpdateCommand(
    UUID reviewId,
    String text,
    BigDecimal rating
) {
}
