package com.flowguard.saga.infrastructure.kafka;

import com.flowguard.common.events.*;
import com.flowguard.saga.domain.model.SagaInstance;
import com.flowguard.saga.domain.service.SagaOrchestrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SagaKafkaConsumer {

    private final SagaOrchestrationService orchestrationService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.routing-requested}")
    private String routingRequestedTopic;

    @Value("${kafka.topics.transaction-completed}")
    private String transactionCompletedTopic;

    /**
     * Écoute tx.submitted → démarre la saga
     */
    @KafkaListener(
            topics = "${kafka.topics.transaction-submitted}",
            groupId = "saga-orchestrator-group"
    )
    public void onTransactionSubmitted(@Payload TransactionSubmittedEvent event) {
        log.info("Saga reçoit tx.submitted : {}", event.getTransactionId());
        orchestrationService.onTransactionSubmitted(event);
        // Ici on attend juste — le fraud-engine va analyser
        // et publier sur tx.fraud-checked
    }

    /**
     * Écoute tx.fraud-checked → décide routing ou échec
     */
    @KafkaListener(
            topics = "${kafka.topics.fraud-checked}",
            groupId = "saga-orchestrator-group"
    )
    public void onFraudChecked(@Payload FraudCheckedEvent event) {
        log.info("Saga reçoit tx.fraud-checked : {}", event.getTransactionId());

        SagaInstance saga = orchestrationService.onFraudChecked(event);

        if (saga.getCurrentStep().name().equals("ROUTING")) {
            // Fraude OK → on demande le routing
            RoutingRequestedEvent routingEvent =
                    orchestrationService.buildRoutingRequest(saga);
            kafkaTemplate.send(
                    routingRequestedTopic,
                    saga.getTransactionId().toString(),
                    routingEvent
            );
            log.info("Routing demandé pour : {}", saga.getTransactionId());

        } else {
            // Fraude rejetée → on publie l'événement final FAILED
            TransactionCompletedEvent completedEvent =
                    orchestrationService.buildCompletedEvent(saga);
            kafkaTemplate.send(
                    transactionCompletedTopic,
                    saga.getTransactionId().toString(),
                    completedEvent
            );
            log.warn("Saga échouée (fraude) pour : {}", saga.getTransactionId());
        }
    }

    /**
     * Écoute tx.routing-result → complète ou compense la saga
     */
    @KafkaListener(
            topics = "${kafka.topics.routing-result}",
            groupId = "saga-orchestrator-group"
    )
    public void onRoutingResult(@Payload RoutingResultEvent event) {
        log.info("Saga reçoit tx.routing-result : {}", event.getTransactionId());

        SagaInstance saga = orchestrationService.onRoutingResult(event);

        // Dans tous les cas (succès ou échec) on publie l'événement final
        TransactionCompletedEvent completedEvent =
                orchestrationService.buildCompletedEvent(saga);
        kafkaTemplate.send(
                transactionCompletedTopic,
                saga.getTransactionId().toString(),
                completedEvent
        );

        log.info("Saga terminée — status: {} pour: {}",
                saga.getStatus(), saga.getTransactionId());
    }
}