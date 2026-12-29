package com.sprint.mopl.sse.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class InMemorySseEmitterStoreTest {

    private final InMemorySseEmitterStore store = new InMemorySseEmitterStore();

    @Test
    @DisplayName("같은 회원의 연결을 동시에 더하고 지워도 남아야 할 연결만 남는다")
    void addAndRemoveConcurrently() {
        UUID userId = UUID.randomUUID();
        List<SseEmitter> closing = emitters(500);
        List<SseEmitter> opening = emitters(500);
        closing.forEach(emitter -> store.add(userId, emitter));

        Stream.<Runnable>concat(
            closing.stream().map(emitter -> () -> store.remove(userId, emitter)),
            opening.stream().map(emitter -> () -> store.add(userId, emitter))
        ).toList().parallelStream().forEach(Runnable::run);

        assertThat(store.findAll(userId)).containsExactlyInAnyOrderElementsOf(opening);
    }

    private static List<SseEmitter> emitters(int count) {
        return IntStream.range(0, count).mapToObj(i -> new SseEmitter()).toList();
    }
}
