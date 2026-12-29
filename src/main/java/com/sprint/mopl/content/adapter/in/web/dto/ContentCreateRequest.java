package com.sprint.mopl.content.adapter.in.web.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.content.application.dto.ContentCreateCommand;

public record ContentCreateRequest(
    @NotNull(message = "콘텐츠 타입은 필수입니다.")
    ContentType type,

    @NotBlank(message = "제목은 필수입니다.")
    @Size(max = 255, message = "제목은 255자 이하여야 합니다.")
    String title,

    @NotBlank(message = "설명은 필수입니다.")
    String description,

    @NotNull(message = "태그 목록은 필수입니다.")
    List<@NotBlank(message = "태그는 비어 있을 수 없습니다.") @Size(max = 50, message = "태그는 50자 이하여야 합니다.") String> tags
) {
    public ContentCreateCommand toCommand() {
        return new ContentCreateCommand(this.type, this.title, this.description, this.tags);
    }
}
