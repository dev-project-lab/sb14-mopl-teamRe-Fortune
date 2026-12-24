package com.sprint.mopl.review.application.dto;

import java.util.UUID;

import com.sprint.mopl.common.dto.UserSummary;

public record ReviewDto(
    UUID id,
    UUID contentId,
    UserSummary author,
    String text,
    Double rating
) {
}
