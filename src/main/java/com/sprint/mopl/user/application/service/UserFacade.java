package com.sprint.mopl.user.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;

/**
 * User 유스케이스의 진입점.
 * UserService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class UserFacade {

    private final UserService userService;

    public UserDto signup(UserCreateCommand command) {
        return userService.create(command);
    }
}
