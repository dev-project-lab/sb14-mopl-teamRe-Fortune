package com.sprint.mopl.content.application.dto;

import java.util.List;

import com.sprint.mopl.common.dto.ContentType;

public record ContentCreateCommand(
    ContentType type,
    String title,
    String description,
    List<String> tags
) {
}
