package com.sprint.mopl.conversation.adapter.in.web;

import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.conversation.adapter.in.web.dto.ConversationCreateRequest;
import com.sprint.mopl.conversation.application.dto.ConversationDto;
import com.sprint.mopl.conversation.application.service.ConversationFacade;

/**
 * 대화방 API 컨트롤러. ConversationFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/conversations")
public class ConversationController implements ConversationApi {

    private final ConversationFacade conversationFacade;

    @Override
    @PostMapping
    public ConversationDto create(
        @AuthenticationPrincipal TokenSubject subject,
        @RequestBody ConversationCreateRequest request
    ) {
        return conversationFacade.create(request.toCommand(subject.userId()));
    }

    @Override
    @GetMapping("/with")
    public ConversationDto findWith(
        @AuthenticationPrincipal TokenSubject subject,
        @RequestParam("userId") UUID withUserId // API 명세의 userId 는 내가 아니라 상대다
    ) {
        return conversationFacade.getConversationWith(subject.userId(), withUserId);
    }

    @Override
    @GetMapping("/{conversationId}")
    public ConversationDto find(
        @AuthenticationPrincipal TokenSubject subject,
        @PathVariable UUID conversationId
    ) {
        return conversationFacade.getConversation(conversationId, subject.userId());
    }
}
