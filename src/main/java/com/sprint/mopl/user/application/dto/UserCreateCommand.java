package com.sprint.mopl.user.application.dto;

public record UserCreateCommand(
    String name,
    String email,
    String password
) {
}
