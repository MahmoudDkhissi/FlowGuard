package com.flowguard.common.enums;

/**
 * Représente tous les états possibles d'une transaction
 * dans le système FlowGuard.
 * Le cycle de vie normal :
 * SUBMITTED → FRAUD_CHECKING → FRAUD_APPROVED → ROUTING → COMPLETED
 * Le cycle de vie en cas d'échec :
 * SUBMITTED → FRAUD_CHECKING → FRAUD_REJECTED → FAILED
 * ou
 * SUBMITTED → FRAUD_CHECKING → FRAUD_APPROVED → ROUTING → FAILED → COMPENSATED
 */
public enum TransactionStatus {
    SUBMITTED,        // Transaction reçue, pas encore traitée
    FRAUD_CHECKING,   // En cours de vérification fraude
    FRAUD_APPROVED,   // Fraude OK, en attente de routing
    FRAUD_REJECTED,   // Rejetée pour fraude détectée
    ROUTING,          // En cours d'envoi vers le PSP
    COMPLETED,        // Paiement confirmé par le PSP
    FAILED,           // Échec quelque part dans le pipeline
    COMPENSATED       // Saga compensée (remboursement si nécessaire)
}