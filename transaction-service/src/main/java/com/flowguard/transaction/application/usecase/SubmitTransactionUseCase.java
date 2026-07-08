package com.flowguard.transaction.application.usecase;

import com.flowguard.transaction.domain.model.Transaction;
import com.flowguard.transaction.domain.port.TransactionEventPublisher;
import com.flowguard.transaction.domain.port.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SubmitTransactionUseCase {

    private final TransactionRepository transactionRepository;
    private final TransactionEventPublisher eventPublisher;

    /**
     * @Transactional garantit que la sauvegarde DB et la publication
     * Kafka sont atomiques du point de vue de l'application.
     * Note : on utilise l'Outbox Pattern en production pour une
     * garantie absolue. Ici on garde simple pour commencer.
     */
    @Transactional
    public Transaction execute(
            UUID merchantId,
            BigDecimal amount,
            String currency,
            String cardToken,
            String idempotencyKey,
            String clientIp,
            String deviceFingerprint
    ) {
        // 1. Idempotence : même clé = même réponse, pas de double traitement
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.warn("Transaction déjà soumise avec la clé : {}", idempotencyKey);
            throw new IllegalStateException("Transaction déjà soumise avec cette clé d'idempotence");
        }


        // 2. Créer la transaction via la factory method du domain
        Transaction transaction = Transaction.create(
                merchantId, amount, currency,
                cardToken, idempotencyKey,
                clientIp, deviceFingerprint
        );

        // 3. Sauvegarder en base
        Transaction saved = transactionRepository.save(transaction);
        log.info("Transaction sauvegardée : {}", saved.getId());

        // 4. Publier sur Kafka — notifie tous les services intéressés
        eventPublisher.publishTransactionSubmitted(saved);
        log.info("Événement tx.submitted publié pour : {}", saved.getId());

        return saved;
    }
}