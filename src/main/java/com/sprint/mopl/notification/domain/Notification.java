package com.sprint.mopl.notification.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(nullable = false)
    private UUID receiverId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationLevel level;

    public static Notification create(UUID receiverId, String title, String content, NotificationLevel level) {
        Notification notification = new Notification();
        notification.receiverId = receiverId;
        notification.title = title;
        notification.content = content;
        notification.level = level;
        return notification;
    }

    public boolean isReceivedBy(UUID userId) {
        return receiverId.equals(userId);
    }
}
