package com.sprint.mopl.notification.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.notification.domain.Notification;

public interface NotificationRepository extends JpaRepository<Notification, UUID>, NotificationQueryRepository {
}
