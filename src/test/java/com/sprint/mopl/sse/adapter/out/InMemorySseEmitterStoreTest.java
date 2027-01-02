package com.sprint.mopl.sse.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;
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

    @Test
    @DisplayName("하나뿐인 연결을 지우는 순간에 새 연결을 더해도 새 연결은 남는다")
    void keepNewConnectionWhenLastOneIsRemoved() {
        int count = 200_000; // 드물게 겹치므로 회원을 바꿔 가며 여러 번 한다
        List<UUID> userIds = IntStream.range(0, count).mapToObj(i -> UUID.randomUUID()).toList();
        List<SseEmitter> closing = emitters(count);
        List<SseEmitter> opening = emitters(count);
        IntStream.range(0, count).forEach(i -> store.add(userIds.get(i), closing.get(i)));

        CyclicBarrier sameTime = new CyclicBarrier(2);
        CompletableFuture.allOf(
            runEach(count, sameTime, i -> store.remove(userIds.get(i), closing.get(i))),
            runEach(count, sameTime, i -> store.add(userIds.get(i), opening.get(i)))
        ).join();

        assertThat(IntStream.range(0, count)
            .filter(i -> !store.findAll(userIds.get(i)).equals(List.of(opening.get(i)))))
            .as("새 연결만 남지 않은 회원").isEmpty();
    }

    @Test
    @DisplayName("연결 목록을 도는 중에 다른 연결을 더하고 지워도 끝까지 돈다")
    void iterateWhileChanging() {
        UUID userId = UUID.randomUUID();
        emitters(20).forEach(emitter -> store.add(userId, emitter));
        AtomicBoolean finished = new AtomicBoolean();
        CompletableFuture<Void> changing = CompletableFuture.runAsync(() -> {
            while (!finished.get()) {
                SseEmitter emitter = new SseEmitter();
                store.add(userId, emitter);
                store.remove(userId, emitter);
            }
        });

        try {
            assertThatCode(() -> {
                for (int i = 0; i < 20_000; i++) {
                    for (SseEmitter emitter : store.findAll(userId)) {
                        assertThat(emitter).isNotNull();
                    }
                }
            }).doesNotThrowAnyException();
        } finally {
            finished.set(true);
            changing.join();
        }
    }

    // 두 작업이 매번 같은 순간에 출발한다
    private static CompletableFuture<Void> runEach(int count, CyclicBarrier sameTime, IntConsumer action) {
        return CompletableFuture.runAsync(() -> {
            for (int i = 0; i < count; i++) {
                try {
                    sameTime.await();
                } catch (Exception exception) {
                    throw new IllegalStateException(exception);
                }
                action.accept(i);
            }
        });
    }

    private static List<SseEmitter> emitters(int count) {
        return IntStream.range(0, count).mapToObj(i -> new SseEmitter()).toList();
    }
}
