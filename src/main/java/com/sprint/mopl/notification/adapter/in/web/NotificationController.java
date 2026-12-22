package com.sprint.mopl.notification.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 알림 API 컨트롤러. NotificationFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController implements NotificationApi {
}
