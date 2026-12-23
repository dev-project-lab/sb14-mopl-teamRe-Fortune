package com.sprint.mopl.users.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Users 유스케이스의 진입점.
 * UsersService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class UsersFacade {

    private final UsersService usersService;
}
