package com.sprint.mopl.user.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.sprint.mopl.user.application.dto.UserCreateCommand;

public record UserCreateRequest(
    @Schema(description = "이름")
    @NotBlank(message = "이름은 필수입니다.")
    @Size(min = 2, max = 100, message = "이름은 최소 2자, 최대 100자까지 입력할 수 있습니다.")
    String name,

    @Schema(description = "이메일")
    @NotBlank(message = "이메일은 필수입니다.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    @Size(max = 255, message = "이메일은 255자 이하여야 합니다.")
    String email,

    @Schema(description = "비밀번호")
    @NotBlank(message = "비밀번호는 필수 입니다.")
    @Size(min = 8, max = 64, message = "비밀번호는 8자 이상 64자 이하여야 합니다.")
    @Pattern(
        regexp = "^(?=.*[a-zA-Z])(?=.*\\d)[\\x21-\\x7E]+$",
        message = "비밀번호는 영문자와 숫자를 각각 1개 이상 포함해야 하며, 한글과 공백은 사용할 수 없습니다."
    )
    String password
) {
    public UserCreateCommand toCommand() {
        return new UserCreateCommand(this.name, this.email, this.password);
    }
}
