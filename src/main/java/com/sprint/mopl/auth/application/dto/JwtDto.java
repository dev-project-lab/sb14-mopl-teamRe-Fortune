package com.sprint.mopl.auth.application.dto;

import com.sprint.mopl.user.application.dto.UserDto;

public record JwtDto(
    UserDto userDto,
    String accessToken
) {
}
