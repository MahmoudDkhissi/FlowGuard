package com.flowguard.notification.infrastructure.persistence.repository;

import com.flowguard.notification.infrastructure.persistence.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaNotificationRepository
        extends JpaRepository<NotificationEntity, UUID> {
}