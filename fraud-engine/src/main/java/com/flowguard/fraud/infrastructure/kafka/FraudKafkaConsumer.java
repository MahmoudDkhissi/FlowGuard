package com.flowguard.fraud.infrastructure.kafka;

import com.flowguard.common.events.FraudCheckedEvent;
import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.common.enums.TransactionStatus;
import com.flowguard.fraud.domain.model.FraudAnalysis;
import com.flowguard.fraud.domain.service.FraudScoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class FraudKafkaConsumer {

    private final FraudScoringService fraudScoringService;
    private final KafkaTemplate<String, FraudCheckedEvent> kafkaTemplate;

    @Value("${kafka.topics.fraud-checked}")
    private String fraudCheckedTopic;

    /**
     * @KafkaListener : Spring écoute le topic "tx.submitted"
     * Dès qu'un message arrive, cette méthode est appelée automatiquement.
     *
     * @Payload : le corps du message (désérialisé en TransactionSubmittedEvent)
     * @Header  : métadonnées Kafka (offset, partition, clé...)
     */
    @KafkaListener(
            topics = "${kafka.topics.transaction-submitted}",
            groupId = "fraud-engine-group"
    )
    public void onTransactionSubmitted(
            @Payload TransactionSubmittedEvent event,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset
    ) {
        log.info("Message reçu — partition: {} offset: {} transactionId: {}",
                partition, offset, event.getTransactionId());

        // Analyse de fraude
        FraudAnalysis analysis = fraudScoringService.analyze(event);

        // Construction de l'événement résultat
        FraudCheckedEvent result = FraudCheckedEvent.builder()
                .transactionId(event.getTransactionId())
                .status(analysis.isApproved()
                        ? TransactionStatus.FRAUD_APPROVED
                        : TransactionStatus.FRAUD_REJECTED)
                .riskScore(analysis.getRiskScore())
                .triggerRule(analysis.getTriggerRule())
                .checkedAt(LocalDateTime.now())
                .build();

        // Publication du résultat sur Kafka
        kafkaTemplate.send(
                fraudCheckedTopic,
                event.getTransactionId().toString(),
                result
        );

        log.info("Résultat publié — transactionId: {} status: {}",
                event.getTransactionId(), result.getStatus());
    }
}