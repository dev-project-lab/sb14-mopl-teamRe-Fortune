package com.sprint.mopl.user.adapter.in.web.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import com.sprint.mopl.user.application.dto.UserRoleUpdateCommand;

public record UserRoleUpdateRequest(
    @Schema(description = "권한", allowableValues = {"ADMIN", "USER"})
    @NotBlank(message = "권한은 필수값입니다.")
    String role
) {

    public UserRoleUpdateCommand toCommand(UUID principalId, UUID userId) {
        return new UserRoleUpdateCommand(principalId, userId, this.role);
    }
}
