package com.sprint.mopl.sse.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 열려 있는 SSE 연결을 회원별로 보관한다. 한 회원이 탭마다 연결을 하나씩 가질 수 있다.
 */
public interface SseEmitterStore {

    void add(UUID userId, SseEmitter emitter);

    void remove(UUID userId, SseEmitter emitter);

    List<SseEmitter> findAll(UUID userId); // 연결이 없으면 빈 목록

    Map<UUID, List<SseEmitter>> findAll(); // 접속한 모든 회원의 연결
}
