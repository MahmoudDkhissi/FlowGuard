package com.flowguard.notification.domain.port;

import com.flowguard.notification.domain.model.Notification;

import java.util.UUID;

public interface NotificationRepository {
    Notification save(Notification notification);
}