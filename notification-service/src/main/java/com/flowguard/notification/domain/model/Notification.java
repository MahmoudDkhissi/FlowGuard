package com.flowguard.notification.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class Notification {

    private final UUID id;
    private final UUID transactionId;
    private final UUID merchantId;
    private final NotificationType type;
    private NotificationStatus status;
    private final String payload;       // JSON à envoyer au marchand
    private final String webhookUrl;
    private int attemptCount;
    private Integer lastResponseCode;
    private String lastResponseBody;
    private final LocalDateTime createdAt;
    private LocalDateTime sentAt;

    /**
     * Factory method — crée une notification depuis un event Kafka.
     */
    public static Notification create(
            UUID transactionId,
            UUID merchantId,
            NotificationType type,
            String payload,
            String webhookUrl
    ) {
        return Notification.builder()
                .id(UUID.randomUUID())
                .transactionId(transactionId)
                .merchantId(merchantId)
                .type(type)
                .status(NotificationStatus.PENDING)
                .payload(payload)
                .webhookUrl(webhookUrl)
                .attemptCount(0)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // Transitions d'état
    public void markAsSent(int responseCode, String responseBody) {
        this.status = NotificationStatus.SENT;
        this.lastResponseCode = responseCode;
        this.lastResponseBody = responseBody;
        this.sentAt = LocalDateTime.now();
    }

    public void markAsFailed(int responseCode, String responseBody) {
        this.attemptCount++;
        this.status = NotificationStatus.FAILED;
        this.lastResponseCode = responseCode;
        this.lastResponseBody = responseBody;
    }

    public void markAsExhausted() {
        this.status = NotificationStatus.EXHAUSTED;
    }

    public boolean canRetry(int maxRetries) {
        return this.attemptCount < maxRetries;
    }
}