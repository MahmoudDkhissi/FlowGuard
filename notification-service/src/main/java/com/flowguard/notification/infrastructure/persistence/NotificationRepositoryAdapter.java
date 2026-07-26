package com.flowguard.notification.infrastructure.persistence;

import com.flowguard.notification.domain.model.Notification;
import com.flowguard.notification.domain.port.NotificationRepository;
import com.flowguard.notification.infrastructure.persistence.entity.NotificationEntity;
import com.flowguard.notification.infrastructure.persistence.repository.JpaNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepository {

    private final JpaNotificationRepository jpaRepository;

    @Override
    public Notification save(Notification notification) {
        return toDomain(jpaRepository.save(toEntity(notification)));
    }

    private NotificationEntity toEntity(Notification n) {
        return NotificationEntity.builder()
                .id(n.getId())
                .transactionId(n.getTransactionId())
                .merchantId(n.getMerchantId())
                .notificationType(n.getType())
                .status(n.getStatus())
                .payload(n.getPayload())
                .webhookUrl(n.getWebhookUrl())
                .attemptCount(n.getAttemptCount())
                .lastResponseCode(n.getLastResponseCode())
                .lastResponseBody(n.getLastResponseBody())
                .createdAt(n.getCreatedAt())
                .sentAt(n.getSentAt())
                .build();
    }

    private Notification toDomain(NotificationEntity e) {
        return Notification.builder()
                .id(e.getId())
                .transactionId(e.getTransactionId())
                .merchantId(e.getMerchantId())
                .type(e.getNotificationType())
                .status(e.getStatus())
                .payload(e.getPayload())
                .webhookUrl(e.getWebhookUrl())
                .attemptCount(e.getAttemptCount())
                .lastResponseCode(e.getLastResponseCode())
                .lastResponseBody(e.getLastResponseBody())
                .createdAt(e.getCreatedAt())
                .sentAt(e.getSentAt())
                .build();
    }
}