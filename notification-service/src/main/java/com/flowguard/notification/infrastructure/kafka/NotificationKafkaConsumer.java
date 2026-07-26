package com.flowguard.notification.infrastructure.kafka;

import com.flowguard.common.events.TransactionCompletedEvent;
import com.flowguard.notification.domain.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationKafkaConsumer {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = "${kafka.topics.transaction-completed}",
            groupId = "notification-service-group"
    )
    public void onTransactionCompleted(
            @Payload TransactionCompletedEvent event
    ) {
        log.info("Notification reçue — transaction: {} status: {}",
                event.getTransactionId(),
                event.getFinalStatus());

        notificationService.processTransactionCompleted(event);
    }
}