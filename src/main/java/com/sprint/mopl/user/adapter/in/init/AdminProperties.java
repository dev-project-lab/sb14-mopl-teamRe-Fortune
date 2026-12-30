package com.sprint.mopl.user.adapter.in.init;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties(prefix = "mopl.admin")
public record AdminProperties(
    @NotBlank @Email String email,
    @NotBlank @Size(min = 8) String password
) {
}
