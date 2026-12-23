package com.sprint.mopl.sse.adapter.in.event;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.sse.application.service.SseService;

/**
 * 알림, DM 생성 이벤트를 받아 SseService 로 전달한다.
 */
@Component
@RequiredArgsConstructor
public class SseEventListener {

    private final SseService sseService;
}
