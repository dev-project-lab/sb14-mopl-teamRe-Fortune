package com.sprint.mopl.user.adapter.in.web.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.sprint.mopl.user.application.dto.UserUpdateCommand;

public record UserUpdateRequest(
    @Schema(description = "이름")
    @Size(min = 2, max = 100, message = "이름은 최소 2자, 최대 100자까지 입력할 수 있습니다.")
    @Pattern(regexp = "(?s).*\\S.*", message = "이름은 공백일 수 없습니다.")
    String name
) {

    public UserUpdateCommand toCommand(UUID principalId, UUID userId) {
        return new UserUpdateCommand(principalId, userId, this.name);
    }
}
