package com.sprint.mopl.content.application.dto;

import java.util.List;
import java.util.UUID;

import com.sprint.mopl.common.dto.ContentType;

public record ContentDto(
    UUID id,
    ContentType type,
    String title,
    String description,
    String thumbnailUrl,
    List<String> tags,
    double averageRating,
    int reviewCount,
    long watcherCount
) {
}
