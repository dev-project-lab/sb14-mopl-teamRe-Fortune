package com.sprint.mopl.common.dto;

import java.util.List;
import java.util.UUID;

public record ContentSummary(
    UUID id,
    ContentType type,
    String title,
    String description,
    String thumbnailUrl,
    List<String> tags,
    double averageRating, // 원시 타입이라 null이 들어갈 수 없고 기본값은 0.0
    int reviewCount
) {
    public ContentSummary {
        tags = tags == null ? List.of() : List.copyOf(tags);
    }
}
