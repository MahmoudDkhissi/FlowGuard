package com.flowguard.routing.infrastructure.kafka;

import com.flowguard.common.events.RoutingRequestedEvent;
import com.flowguard.common.events.RoutingResultEvent;
import com.flowguard.routing.domain.model.RoutingDecision;
import com.flowguard.routing.domain.service.RoutingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoutingKafkaConsumer {

    private final RoutingService routingService;
    private final KafkaTemplate<String, RoutingResultEvent> kafkaTemplate;

    @Value("${kafka.topics.routing-result}")
    private String routingResultTopic;

    @KafkaListener(
            topics = "${kafka.topics.routing-requested}",
            groupId = "routing-service-group"
    )
    public void onRoutingRequested(@Payload RoutingRequestedEvent event) {
        log.info("Routing demandé pour: {}", event.getTransactionId());

        // Tente le routing sur les PSPs disponibles
        RoutingDecision decision = routingService.route(event);

        // Construit et publie le résultat
        RoutingResultEvent result = RoutingResultEvent.builder()
                .transactionId(event.getTransactionId())
                .success(decision.isSuccess())
                .pspReference(decision.getPspReference())
                .failureReason(decision.getFailureReason())
                .processedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(
                routingResultTopic,
                event.getTransactionId().toString(),
                result
        );

        log.info("Résultat routing publié — success: {} psp: {}",
                decision.isSuccess(), decision.getSelectedPsp());
    }
}