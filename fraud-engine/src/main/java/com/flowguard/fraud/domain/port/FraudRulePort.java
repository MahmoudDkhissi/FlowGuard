package com.flowguard.fraud.domain.port;

import com.flowguard.common.events.TransactionSubmittedEvent;

/**
 * Interface que chaque règle de fraude doit implémenter.
 * C'est le Strategy Pattern :
 * - chaque règle est une stratégie interchangeable
 * - le FraudScoringService applique toutes les stratégies
 * - ajouter une nouvelle règle = créer une nouvelle classe
 *   qui implémente cette interface, sans toucher au reste
 */
public interface FraudRulePort {

    /**
     * Calcule le score de risque pour cette règle.
     * @return valeur entre 0.0 (aucun risque) et 1.0 (risque maximal)
     */
    double evaluate(TransactionSubmittedEvent transaction);

    /**
     * Nom de la règle — utilisé dans les logs et les events
     */
    String getRuleName();
}