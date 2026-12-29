package com.sprint.mopl.sse.adapter.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.sprint.mopl.sse.application.port.out.SseEmitterStore;

/**
 * 이 서버의 메모리에 보관한다. 서버를 다시 켜면 비워지고, 다른 서버의 연결은 알지 못한다.
 */
@Component
public class InMemorySseEmitterStore implements SseEmitterStore {

    // 목록은 고치지 않고 새로 만들어 바꾼다. 보내는 도중에 다른 스레드가 연결을 더하거나 지워도 안전하다
    private final Map<UUID, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    @Override
    public void add(UUID userId, SseEmitter emitter) {
        emitters.merge(userId, List.of(emitter),
            (current, added) -> Stream.concat(current.stream(), added.stream()).toList());
    }

    @Override
    public void remove(UUID userId, SseEmitter emitter) {
        emitters.computeIfPresent(userId, (id, current) -> {
            List<SseEmitter> remaining = current.stream().filter(each -> each != emitter).toList();
            return remaining.isEmpty() ? null : remaining; // null 이면 회원도 함께 지워진다
        });
    }

    @Override
    public List<SseEmitter> findAll(UUID userId) {
        return emitters.getOrDefault(userId, List.of());
    }

    @Override
    public Map<UUID, List<SseEmitter>> findAll() {
        return Map.copyOf(emitters);
    }
}
