package com.sprint.mopl.directmessage.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * DirectMessage 유스케이스의 진입점.
 * DirectMessageService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class DirectMessageFacade {

    private final DirectMessageService directMessageService;
}
