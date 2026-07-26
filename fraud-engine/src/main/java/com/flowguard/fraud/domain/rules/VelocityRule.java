package com.flowguard.fraud.domain.rules;

import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.fraud.domain.port.FraudRulePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Vérifie la vélocité : trop de transactions sur la même carte
 * dans une courte fenêtre de temps = suspect.
 *
 * Implémentation :
 * - Clé Redis : "velocity:{cardToken}"
 * - Valeur : compteur d'appels
 * - TTL : 60 secondes (fenêtre glissante)
 *
 * Pourquoi Redis et pas PostgreSQL ?
 * On a besoin d'une réponse en < 5ms.
 * Redis : < 1ms ✅
 * PostgreSQL : 5-20ms selon la charge ❌ trop lent pour ce besoin
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VelocityRule implements FraudRulePort {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${fraud.velocity.max-transactions:5}")
    private int maxTransactions;

    @Value("${fraud.velocity.window-seconds:60}")
    private int windowSeconds;

    private static final String KEY_PREFIX = "velocity:";

    @Override
    public double evaluate(TransactionSubmittedEvent transaction) {
        String key = KEY_PREFIX + transaction.getCardToken();

        // INCR : incrémente le compteur atomiquement
        // Si la clé n'existe pas, Redis la crée avec la valeur 1
        Long count = redisTemplate.opsForValue().increment(key);

        // On définit le TTL uniquement au premier appel
        if (count != null && count == 1) {
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
        }

        log.debug("Velocity check — carte: {} count: {}/{}",
                transaction.getCardToken(), count, maxTransactions);

        if (count == null || count <= maxTransactions) {
            return 0.0; // Pas de risque
        }

        // Score proportionnel au dépassement
        // 6 transactions pour max 5 → score 0.2
        // 10 transactions pour max 5 → score 1.0 (plafonné)
        double score = Math.min(1.0,
                (double)(count - maxTransactions) / maxTransactions);

        log.warn("Velocity exceeded — carte: {} count: {} score: {}",
                transaction.getCardToken(), count, score);

        return score;
    }

    @Override
    public String getRuleName() {
        return "VELOCITY_RULE";
    }
}