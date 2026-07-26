package com.flowguard.saga.domain.model;

public enum SagaStatus {
    IN_PROGRESS,    // Saga en cours d'exécution
    COMPLETED,      // Terminée avec succès
    FAILED,         // Terminée en échec
    COMPENSATED     // Compensée après échec
}