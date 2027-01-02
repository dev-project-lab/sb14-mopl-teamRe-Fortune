package com.sprint.mopl.notification.adapter.in.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.notification.application.service.NotificationFacade;

/**
 * 알림 API 컨트롤러. NotificationFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController implements NotificationApi {

    private final NotificationFacade notificationFacade;

    @Override
    @DeleteMapping("/{notificationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
        @AuthenticationPrincipal TokenSubject subject,
        @PathVariable UUID notificationId
    ) {
        notificationFacade.delete(notificationId, subject.userId());
    }
}
