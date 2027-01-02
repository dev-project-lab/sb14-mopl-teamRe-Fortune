package com.sprint.mopl.sse.application.service;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter.SseEventBuilder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.sse.application.port.out.SseEmitterStore;

/**
 * SSE 연결과 전송을 담당한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SseService {

    private static final long NO_TIMEOUT = 0L; // 정하지 않으면 Tomcat 기본값인 30초에 끊긴다

    private final SseEmitterStore emitterStore;

    public SseEmitter connect(UUID userId) {
        SseEmitter emitter = new SseEmitter(NO_TIMEOUT);
        emitter.onCompletion(() -> emitterStore.remove(userId, emitter)); // 오류로 끝나도 불린다
        emitterStore.add(userId, emitter);
        send(userId, emitter, SseEmitter.event().comment("connected")); // 200 은 처음 보낼 때 나간다. 없으면 다음 신호까지 화면이 기다린다
        return emitter;
    }

    /**
     * 회원의 모든 연결에 보낸다. 부른 스레드가 직접 보내고, 접속하지 않은 회원이면 아무 일도 하지 않는다.
     */
    public void send(UUID userId, String eventName, Object data) {
        for (SseEmitter emitter : emitterStore.findAll(userId)) {
            send(userId, emitter, SseEmitter.event().name(eventName).data(data, MediaType.APPLICATION_JSON));
        }
    }

    /**
     * 연결이 살아 있다고 알린다. 화면은 45초 동안 아무것도 받지 못하면 다시 연결한다.
     * 말없이 끊긴 연결도 이때 보내다 실패해서 지워진다.
     */
    @Scheduled(fixedRate = 30, timeUnit = TimeUnit.SECONDS)
    public void sendHeartbeat() {
        emitterStore.findAll().forEach((userId, emitters) ->
            emitters.forEach(emitter -> send(userId, emitter, SseEmitter.event().comment("heartbeat"))));
    }

    // 끊긴 연결은 보내 봐야 알 수 있다. 하나가 실패해도 나머지 연결에는 계속 보낸다
    private void send(UUID userId, SseEmitter emitter, SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException exception) { // 쓰다가 끊김 | 이미 끝난 연결, JSON 으로 바꾸지 못함
            log.debug("[SSE] 보내지 못한 연결을 지웁니다. userId={}", userId, exception);
            emitterStore.remove(userId, emitter);
            emitter.complete(); // 아직 살아 있는 연결이면 닫아서 화면이 바로 다시 연결하게 한다
        }
    }
}
