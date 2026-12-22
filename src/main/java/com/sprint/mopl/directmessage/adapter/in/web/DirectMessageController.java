package com.sprint.mopl.directmessage.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 다이렉트 메시지 API 컨트롤러. DirectMessageFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/direct-messages")
public class DirectMessageController implements DirectMessageApi {
}
