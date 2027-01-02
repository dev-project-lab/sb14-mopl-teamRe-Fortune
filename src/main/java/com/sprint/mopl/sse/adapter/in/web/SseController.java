package com.sprint.mopl.sse.adapter.in.web;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.sse.application.service.SseService;

/**
 * SSE 구독 컨트롤러. SseService 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sse")
public class SseController implements SseApi {

    private final SseService sseService;

    @Override
    @GetMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter connect(
        @AuthenticationPrincipal TokenSubject subject,
        @RequestParam(name = "LastEventId", required = false) UUID lastEventId // 명세에 있어 받기만 한다. 놓친 이벤트는 다시 보내지 않는다
    ) {
        return sseService.connect(subject.userId());
    }
}
