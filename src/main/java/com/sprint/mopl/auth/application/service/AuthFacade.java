package com.sprint.mopl.auth.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.LoginCommand;
import com.sprint.mopl.auth.application.mapper.AuthMapper;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.port.in.UserReader;

/**
 * Auth 유스케이스의 진입점.
 * AuthService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final AuthService authService;
    private final UserReader userReader;
    private final AuthMapper authMapper;

    public JwtDto signIn(LoginCommand command) {
        authService.authenticate(command.email(), command.password());
        UserDto userDto = userReader.getUserByEmail(command.email());

        return authMapper.toDto(userDto, "");
    }
}
