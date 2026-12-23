package com.sprint.mopl.notification.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Notification 유스케이스의 진입점.
 * NotificationService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class NotificationFacade {

    private final NotificationService notificationService;
}
