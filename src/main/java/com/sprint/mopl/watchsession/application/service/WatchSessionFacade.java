package com.sprint.mopl.watchsession.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * WatchSession 유스케이스의 진입점.
 * WatchSessionService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class WatchSessionFacade {

    private final WatchSessionService watchSessionService;
}
