package com.sprint.mopl.auth.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import com.sprint.mopl.auth.application.dto.LoginCommand;

public record LoginRequest(
    @Schema(description = "이메일")
    @NotBlank(message = "이메일은 필수입니다.")
    String username,

    @Schema(description = "비밀번호")
    @NotBlank(message = "비밀번호는 필수입니다.")
    String password
) {

    public LoginCommand toCommand() {
        return new LoginCommand(this.username, this.password);
    }
}
