package com.flowguard.notification.domain.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowguard.common.enums.TransactionStatus;
import com.flowguard.common.events.TransactionCompletedEvent;
import com.flowguard.notification.domain.model.Notification;
import com.flowguard.notification.domain.model.NotificationType;
import com.flowguard.notification.domain.port.NotificationRepository;
import com.flowguard.notification.infrastructure.webhook.WebhookDispatcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final WebhookDispatcher webhookDispatcher;
    private final ObjectMapper objectMapper;

    @Value("${notification.webhook.default-merchant-url}")
    private String defaultMerchantWebhookUrl;

    @Value("${notification.webhook.max-retries}")
    private int maxRetries;

    public void processTransactionCompleted(TransactionCompletedEvent event) {
        log.info("Traitement notification pour transaction: {} status: {}",
                event.getTransactionId(), event.getFinalStatus());

        // Détermine le type de notification selon le statut final
        NotificationType type = resolveNotificationType(event.getFinalStatus());

        // Construit le payload JSON à envoyer au marchand
        String payload = buildPayload(event);

        // En production : récupère l'URL webhook du marchand
        // depuis une table merchants en DB
        // Ici on utilise l'URL par défaut configurée
        String webhookUrl = defaultMerchantWebhookUrl;

        // Crée et sauvegarde la notification
        Notification notification = Notification.create(
                event.getTransactionId(),
                event.getMerchantId(),
                type,
                payload,
                webhookUrl
        );
        notificationRepository.save(notification);

        // Envoie le webhook avec retry automatique
        webhookDispatcher.dispatch(notification, maxRetries);

        // Sauvegarde l'état final après envoi
        notificationRepository.save(notification);
    }

    private NotificationType resolveNotificationType(
            TransactionStatus status
    ) {
        return switch (status) {
            case COMPLETED    -> NotificationType.PAYMENT_SUCCESS;
            case COMPENSATED  -> NotificationType.PAYMENT_COMPENSATED;
            default           -> NotificationType.PAYMENT_FAILED;
        };
    }

    private String buildPayload(TransactionCompletedEvent event) {
        try {
            // Payload JSON envoyé au marchand
            Map<String, Object> payload = Map.of(
                    "transactionId", event.getTransactionId().toString(),
                    "status",        event.getFinalStatus().name(),
                    "amount",        event.getAmount(),
                    "currency",      event.getCurrency(),
                    "completedAt",   event.getCompletedAt().toString(),
                    "failureReason", event.getFailureReason() != null
                            ? event.getFailureReason() : ""
            );
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            log.error("Erreur sérialisation payload", e);
            return "{}";
        }
    }
}