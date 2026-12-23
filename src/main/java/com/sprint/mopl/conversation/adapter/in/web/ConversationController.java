package com.sprint.mopl.conversation.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.conversation.application.service.ConversationFacade;

/**
 * 대화방 API 컨트롤러. ConversationFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/conversations")
public class ConversationController implements ConversationApi {

    private final ConversationFacade conversationFacade;
}
