package com.sprint.mopl.follow.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Follow 유스케이스의 진입점.
 * FollowService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class FollowFacade {

    private final FollowService followService;
}
