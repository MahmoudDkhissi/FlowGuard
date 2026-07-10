package com.flowguard.fraud.domain.service;

import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.fraud.domain.model.FraudAnalysis;
import com.flowguard.fraud.domain.port.FraudRulePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Orchestre toutes les règles de fraude.
 *
 * Spring injecte automatiquement TOUTES les classes qui
 * implémentent FraudRulePort dans cette liste.
 * Si tu ajoutes une nouvelle règle demain → elle est
 * automatiquement incluse sans modifier ce service.
 * C'est le Strategy Pattern + Open/Closed Principle (SOLID).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudScoringService {

    // Spring injecte [VelocityRule, GeoAnomalyRule, HighAmountRule]
    private final List<FraudRulePort> fraudRules;

    @Value("${fraud.risk-threshold:0.7}")
    private double riskThreshold;

    public FraudAnalysis analyze(TransactionSubmittedEvent transaction) {
        log.info("Analyse fraude pour transaction: {}", transaction.getTransactionId());

        double maxScore = 0.0;
        String triggerRule = null;

        // Applique chaque règle et garde le score le plus élevé
        for (FraudRulePort rule : fraudRules) {
            double score = rule.evaluate(transaction);
            log.debug("Règle {} → score: {}", rule.getRuleName(), score);

            if (score > maxScore) {
                maxScore = score;
                triggerRule = rule.getRuleName();
            }
        }

        if (maxScore >= riskThreshold) {
            log.warn("Transaction rejetée — score: {} règle: {} transactionId: {}",
                    maxScore, triggerRule, transaction.getTransactionId());
            return FraudAnalysis.rejected(
                    transaction.getTransactionId().toString(),
                    maxScore,
                    triggerRule
            );
        }

        log.info("Transaction approuvée — score: {} transactionId: {}",
                maxScore, transaction.getTransactionId());
        return FraudAnalysis.approved(
                transaction.getTransactionId().toString(),
                maxScore
        );
    }
}