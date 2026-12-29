package com.sprint.mopl.auth.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Auth 유스케이스의 진입점.
 * AuthService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final AuthService authService;

}
