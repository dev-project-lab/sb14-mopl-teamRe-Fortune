package com.sprint.mopl.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NotificationTest {

    @Test
    @DisplayName("받는 회원의 알림인지 구분한다")
    void distinguishesReceiver() {
        UUID receiverId = UUID.randomUUID();
        Notification notification = Notification.create(receiverId, "새 팔로워", "회원님이 팔로우했습니다.", NotificationLevel.INFO);

        assertThat(notification.isReceivedBy(receiverId)).isTrue();
        assertThat(notification.isReceivedBy(UUID.randomUUID())).isFalse();
    }
}
