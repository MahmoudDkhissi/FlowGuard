package com.flowguard.fraud.domain.rules;

import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.fraud.domain.port.FraudRulePort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Détecte les montants inhabituellement élevés.
 *
 * Règle simple mais efficace :
 * - Montant > 1000€ → score de risque modéré
 * - Montant > 5000€ → score de risque élevé
 * - Montant > 10000€ → score maximal
 *
 * En production : le seuil serait personnalisé par carte
 * basé sur l'historique des transactions.
 */
@Slf4j
@Component
public class HighAmountRule implements FraudRulePort {

    private static final BigDecimal THRESHOLD_LOW    = new BigDecimal("1000");
    private static final BigDecimal THRESHOLD_MEDIUM = new BigDecimal("5000");
    private static final BigDecimal THRESHOLD_HIGH   = new BigDecimal("10000");

    @Override
    public double evaluate(TransactionSubmittedEvent transaction) {
        BigDecimal amount = transaction.getAmount();

        if (amount.compareTo(THRESHOLD_HIGH) >= 0) {
            log.warn("High amount detected: {} {}",
                    amount, transaction.getCurrency());
            return 0.8;
        }

        if (amount.compareTo(THRESHOLD_MEDIUM) >= 0) {
            return 0.5;
        }

        if (amount.compareTo(THRESHOLD_LOW) >= 0) {
            return 0.2;
        }

        return 0.0;
    }

    @Override
    public String getRuleName() {
        return "HIGH_AMOUNT_RULE";
    }
}