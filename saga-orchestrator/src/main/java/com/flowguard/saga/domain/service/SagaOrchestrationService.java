package com.flowguard.saga.domain.service;

import com.flowguard.common.enums.TransactionStatus;
import com.flowguard.common.events.*;
import com.flowguard.saga.domain.model.SagaInstance;
import com.flowguard.saga.domain.port.SagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SagaOrchestrationService {

    private final SagaRepository sagaRepository;

    /**
     * ÉTAPE 1 — Une transaction est soumise.
     * On crée la SagaInstance et on attend le résultat fraude.
     * Le fraud-engine a déjà reçu l'event — on l'écoute en parallèle.
     */
    @Transactional
    public SagaInstance onTransactionSubmitted(TransactionSubmittedEvent event) {
        log.info("Saga démarrée pour transaction: {}", event.getTransactionId());

        SagaInstance saga = SagaInstance.start(
                event.getTransactionId(),
                event.getMerchantId(),
                event.getAmount(),
                event.getCurrency(),
                event.getCardToken()
        );

        return sagaRepository.save(saga);
    }

    /**
     * ÉTAPE 2 — Le fraud-engine a répondu.
     * Deux cas : approuvé → on passe au routing / rejeté → on échoue.
     */
    @Transactional
    public SagaInstance onFraudChecked(FraudCheckedEvent event) {
        SagaInstance saga = findSaga(event.getTransactionId());

        if (event.getStatus() == TransactionStatus.FRAUD_APPROVED) {
            log.info("Fraude OK → passage au routing : {}", event.getTransactionId());
            saga.onFraudApproved();
        } else {
            log.warn("Fraude détectée → échec saga : {} règle: {}",
                    event.getTransactionId(), event.getTriggerRule());
            saga.onFraudRejected("Fraude détectée : " + event.getTriggerRule());
        }

        return sagaRepository.save(saga);
    }

    /**
     * ÉTAPE 3 — Le routing-service a répondu.
     * Succès → saga complétée / Échec → compensation déclenchée.
     */
    @Transactional
    public SagaInstance onRoutingResult(RoutingResultEvent event) {
        SagaInstance saga = findSaga(event.getTransactionId());

        if (event.isSuccess()) {
            log.info("Routing OK → saga complétée : {}", event.getTransactionId());
            saga.onRoutingSuccess();
        } else {
            log.warn("Routing échoué → compensation : {}", event.getTransactionId());
            saga.onRoutingFailed("Routing échoué : " + event.getFailureReason());
        }

        return sagaRepository.save(saga);
    }

    /**
     * Construction de l'event final à publier sur tx.completed.
     */
    public TransactionCompletedEvent buildCompletedEvent(SagaInstance saga) {
        return TransactionCompletedEvent.builder()
                .transactionId(saga.getTransactionId())
                .merchantId(saga.getMerchantId())
                .amount(saga.getAmount())
                .currency(saga.getCurrency())
                .finalStatus(saga.isCompleted()
                        ? TransactionStatus.COMPLETED
                        : TransactionStatus.FAILED)
                .failureReason(saga.getFailureReason())
                .completedAt(LocalDateTime.now())
                .build();
    }

    /**
     * Construction de l'event de routing à envoyer au routing-service.
     */
    public RoutingRequestedEvent buildRoutingRequest(SagaInstance saga) {
        return RoutingRequestedEvent.builder()
                .transactionId(saga.getTransactionId())
                .merchantId(saga.getMerchantId())
                .amount(saga.getAmount())
                .currency(saga.getCurrency())
                .cardToken(saga.getCardToken())
                .requestedAt(LocalDateTime.now())
                .build();
    }

    private SagaInstance findSaga(UUID transactionId) {
        return sagaRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "Saga introuvable pour transaction: " + transactionId
                ));
    }
}