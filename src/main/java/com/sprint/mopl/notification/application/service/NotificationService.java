package com.sprint.mopl.notification.application.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.notification.adapter.out.persistence.NotificationRepository;
import com.sprint.mopl.notification.application.port.in.NotificationReader;
import com.sprint.mopl.notification.application.port.in.NotificationWriter;
import com.sprint.mopl.notification.domain.Notification;
import com.sprint.mopl.notification.domain.NotificationErrorCode;

/**
 * Notification 도메인 서비스.
 * 입력을 완전한 Notification Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 NotificationReader, NotificationWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService implements NotificationReader, NotificationWriter {

    private final NotificationRepository notificationRepository;

    @Transactional
    public void delete(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new MoplException(NotificationErrorCode.NOTIFICATION_NOT_FOUND,
                Map.of("notificationId", notificationId)));
        if (!notification.isReceivedBy(userId)) {
            throw new MoplException(NotificationErrorCode.NOTIFICATION_ACCESS_DENIED,
                Map.of("notificationId", notificationId));
        }
        notificationRepository.delete(notification);
    }
}
