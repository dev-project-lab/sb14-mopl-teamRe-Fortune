package com.sprint.mopl.auth.adapter.in.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.application.service.AuthService;
import com.sprint.mopl.user.domain.UserRoleChangedEvent;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthEventListener {

    private final AuthService authService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handler(UserRoleChangedEvent event) {
        log.info("User 권한 변경 이벤트 실행 eventId: {}, userId: {}", event.eventId(), event.userId());

        authService.signOutAll(event.userId());

    }
}
