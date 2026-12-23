package com.sprint.mopl.conversation.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Conversation 유스케이스의 진입점.
 * ConversationService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class ConversationFacade {

    private final ConversationService conversationService;
}
