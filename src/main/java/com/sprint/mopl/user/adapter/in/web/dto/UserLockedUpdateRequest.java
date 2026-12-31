package com.sprint.mopl.user.adapter.in.web.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import com.sprint.mopl.user.application.dto.UserLockedUpdateCommand;

public record UserLockedUpdateRequest(
    @Schema(description = "변경할 잠금 상태")
    @NotNull(message = "잠금 상태는 필수값입니다.")
    Boolean locked
) {

    public UserLockedUpdateCommand toCommand(UUID principalId, UUID userId) {
        return new UserLockedUpdateCommand(principalId, userId, this.locked);
    }
}
