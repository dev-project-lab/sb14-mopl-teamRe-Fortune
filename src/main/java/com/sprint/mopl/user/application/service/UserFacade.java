package com.sprint.mopl.user.application.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.domain.User;

/**
 * User 유스케이스의 진입점.
 * UserService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class UserFacade {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public UserDto signup(UserCreateCommand command) {
        String encoded = passwordEncoder.encode(command.password());
        User user = User.create(command.name(), command.email(), encoded);
        User savedUser = userService.create(user);
        return userMapper.toDto(savedUser, null);
    }
}
