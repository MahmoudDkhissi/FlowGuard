package com.flowguard.transaction.domain.port;

import com.flowguard.transaction.domain.model.Transaction;

/**
 * Port sortant — ce que le domain attend de la messagerie.
 * Le domain ne sait pas que c'est Kafka derrière.
 * Demain si tu passes à RabbitMQ, seul l'adapter change.
 */
public interface TransactionEventPublisher {
    void publishTransactionSubmitted(Transaction transaction);
}