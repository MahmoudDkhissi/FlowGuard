package com.flowguard.transaction.domain.port;

import com.flowguard.transaction.domain.model.Transaction;
import java.util.Optional;
import java.util.UUID;

/**
 * Port sortant — ce que le domain attend de la persistance.
 * Le domain ne sait pas si c'est PostgreSQL, MongoDB ou autre.
 * C'est l'adapter infrastructure qui implémente cette interface.
 */
public interface TransactionRepository {
    Transaction save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    boolean existsByIdempotencyKey(String idempotencyKey);
}