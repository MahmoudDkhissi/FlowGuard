package com.flowguard.saga.domain.model;

/**
 * Les étapes possibles dans le cycle de vie d'une Saga.
 * L'ordre est important — on ne peut pas sauter une étape.
 */
public enum SagaStep {
    STARTED,            // Saga créée, attend résultat fraude
    FRAUD_CHECKING,     // En attente de la réponse du fraud-engine
    ROUTING,            // En attente de la réponse du routing-service
    COMPENSATING,       // Échec détecté, compensation en cours
    COMPLETED,          // Tout s'est bien passé ✅
    FAILED,             // Échec non compensable ❌
    COMPENSATED         // Compensation effectuée ✅
}