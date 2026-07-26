package com.flowguard.fraud.domain.model;

import lombok.Builder;
import lombok.Getter;

/**
 * Résultat de l'analyse de fraude pour une transaction.
 * Objet immuable — construit une seule fois, jamais modifié.
 */
@Getter
@Builder
public class FraudAnalysis {

    private final String transactionId;
    private final double riskScore;      // 0.0 = aucun risque, 1.0 = fraude certaine
    private final boolean approved;      // true = passe, false = rejetée
    private final String triggerRule;    // quelle règle a déclenché le rejet

    /**
     * Règle métier : une analyse est approuvée si le score
     * est en dessous du seuil de risque.
     */
    public static FraudAnalysis approved(String transactionId, double riskScore) {
        return FraudAnalysis.builder()
                .transactionId(transactionId)
                .riskScore(riskScore)
                .approved(true)
                .triggerRule(null)
                .build();
    }

    public static FraudAnalysis rejected(
            String transactionId,
            double riskScore,
            String triggerRule
    ) {
        return FraudAnalysis.builder()
                .transactionId(transactionId)
                .riskScore(riskScore)
                .approved(false)
                .triggerRule(triggerRule)
                .build();
    }
}