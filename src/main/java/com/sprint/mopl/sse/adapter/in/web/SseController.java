package com.sprint.mopl.sse.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.sse.application.service.SseService;

/**
 * SSE 구독 컨트롤러. SseService 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sse")
public class SseController implements SseApi {

    private final SseService sseService;
}
