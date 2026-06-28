package com.flowguard.common.events;

import com.flowguard.common.enums.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement publié par le fraud-engine après analyse.
 * Consommé par le routing-service et le saga-orchestrator.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudCheckedEvent {

    private UUID transactionId;

    // FRAUD_APPROVED ou FRAUD_REJECTED
    private TransactionStatus status;

    // Score de risque calculé (0.0 = aucun risque, 1.0 = fraude certaine)
    private Double riskScore;

    // Règle qui a déclenché le rejet, null si approuvé
    // Ex: "VELOCITY_RULE", "GEO_ANOMALY_RULE"
    private String triggerRule;

    private LocalDateTime checkedAt;
}