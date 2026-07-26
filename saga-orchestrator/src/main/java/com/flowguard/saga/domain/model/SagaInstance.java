package com.flowguard.saga.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Représente une instance de Saga — le cycle de vie
 * complet d'une transaction dans le système distribué.
 *
 * Contient toutes les données nécessaires pour coordonner
 * les services et effectuer les compensations si besoin.
 */
@Getter
@Builder
public class SagaInstance {

    private final UUID id;
    private final UUID transactionId;
    private final UUID merchantId;
    private final BigDecimal amount;
    private final String currency;
    private final String cardToken;
    private SagaStep currentStep;
    private SagaStatus status;
    private String failureReason;
    private final LocalDateTime createdAt;

    /**
     * Factory method — crée une nouvelle Saga pour une transaction.
     */
    public static SagaInstance start(
            UUID transactionId,
            UUID merchantId,
            BigDecimal amount,
            String currency,
            String cardToken
    ) {
        return SagaInstance.builder()
                .id(UUID.randomUUID())
                .transactionId(transactionId)
                .merchantId(merchantId)
                .amount(amount)
                .currency(currency)
                .cardToken(cardToken)
                .currentStep(SagaStep.FRAUD_CHECKING)
                .status(SagaStatus.IN_PROGRESS)
                .createdAt(LocalDateTime.now())
                .build();
    }

    /**
     * Transitions d'état — les règles métier de la Saga.
     * Le domain contrôle quelles transitions sont valides.
     */
    public void onFraudApproved() {
        this.currentStep = SagaStep.ROUTING;
    }

    public void onFraudRejected(String reason) {
        this.currentStep = SagaStep.FAILED;
        this.status = SagaStatus.FAILED;
        this.failureReason = reason;
    }

    public void onRoutingSuccess() {
        this.currentStep = SagaStep.COMPLETED;
        this.status = SagaStatus.COMPLETED;
    }

    public void onRoutingFailed(String reason) {
        this.currentStep = SagaStep.COMPENSATING;
        this.status = SagaStatus.FAILED;
        this.failureReason = reason;
    }

    public void onCompensated() {
        this.currentStep = SagaStep.COMPENSATED;
        this.status = SagaStatus.COMPENSATED;
    }

    public boolean isCompleted() {
        return this.status == SagaStatus.COMPLETED;
    }

    public boolean isFailed() {
        return this.status == SagaStatus.FAILED
                || this.status == SagaStatus.COMPENSATED;
    }
}