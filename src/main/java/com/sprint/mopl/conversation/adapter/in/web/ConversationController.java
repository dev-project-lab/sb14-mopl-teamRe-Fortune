package com.sprint.mopl.conversation.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 대화방 API 컨트롤러. ConversationFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/conversations")
public class ConversationController implements ConversationApi {
}
