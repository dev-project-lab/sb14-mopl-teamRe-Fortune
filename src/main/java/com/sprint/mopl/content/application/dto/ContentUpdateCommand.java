package com.sprint.mopl.content.application.dto;

import java.util.List;

public record ContentUpdateCommand(
    String title,
    String description,
    List<String> tags
) {
}
