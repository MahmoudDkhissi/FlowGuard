package com.flowguard.transaction.infrastructure.kafka;

import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.transaction.domain.model.Transaction;
import com.flowguard.transaction.domain.port.TransactionEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaTransactionEventPublisher implements TransactionEventPublisher {

    private final KafkaTemplate<String, TransactionSubmittedEvent> kafkaTemplate;

    @Value("${kafka.topics.transaction-submitted}")
    private String transactionSubmittedTopic;

    @Override
    public void publishTransactionSubmitted(Transaction transaction) {
        TransactionSubmittedEvent event = TransactionSubmittedEvent.builder()
                .transactionId(transaction.getId())
                .merchantId(transaction.getMerchantId())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .cardToken(transaction.getCardToken())
                .idempotencyKey(transaction.getIdempotencyKey())
                .clientIp(transaction.getClientIp())
                .deviceFingerprint(transaction.getDeviceFingerprint())
                .status(transaction.getStatus())
                .submittedAt(transaction.getCreatedAt())
                .build();

        // La clé Kafka = transactionId (String)
        // Pourquoi une clé ? Kafka garantit que tous les messages
        // avec la même clé vont dans la même partition → ordre garanti
        // pour une même transaction
        kafkaTemplate.send(
                transactionSubmittedTopic,
                transaction.getId().toString(),
                event
        );

        log.info("Événement publié sur {} pour transaction {}",
                transactionSubmittedTopic,
                transaction.getId());
    }
}