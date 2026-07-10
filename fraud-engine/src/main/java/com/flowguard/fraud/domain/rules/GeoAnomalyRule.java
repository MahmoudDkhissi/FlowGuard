package com.flowguard.fraud.domain.rules;

import com.flowguard.common.events.TransactionSubmittedEvent;
import com.flowguard.fraud.domain.port.FraudRulePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Détecte les anomalies géographiques.
 *
 * Logique simplifiée pour le portfolio :
 * - On mémorise le pays habituel de chaque carte (basé sur l'IP)
 * - Si une transaction vient d'un pays différent → score élevé
 *
 * En production : on utiliserait une API de géolocalisation IP
 * (MaxMind GeoIP2) pour convertir l'IP en pays.
 * Ici on simule avec un préfixe IP simple.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GeoAnomalyRule implements FraudRulePort {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String KEY_PREFIX = "geo:";
    // TTL de 30 jours — pays habituel de la carte
    private static final Duration TTL = Duration.ofDays(30);

    @Override
    public double evaluate(TransactionSubmittedEvent transaction) {
        if (transaction.getClientIp() == null) {
            return 0.0; // Pas d'IP → pas d'analyse
        }

        String key = KEY_PREFIX + transaction.getCardToken();
        // Extrait le préfixe réseau de l'IP (ex: "192.168" de "192.168.1.1")
        String currentNetwork = extractNetwork(transaction.getClientIp());

        String knownNetwork = redisTemplate.opsForValue().get(key);

        if (knownNetwork == null) {
            // Première transaction → on mémorise le réseau habituel
            redisTemplate.opsForValue().set(key, currentNetwork, TTL);
            return 0.0;
        }

        if (knownNetwork.equals(currentNetwork)) {
            return 0.0; // Réseau habituel → pas de risque
        }

        // Réseau différent → anomalie géographique
        log.warn("Geo anomaly — carte: {} réseau habituel: {} réseau actuel: {}",
                transaction.getCardToken(), knownNetwork, currentNetwork);

        return 0.6; // Score modéré — géo seule n'est pas suffisant pour rejeter
    }

    @Override
    public String getRuleName() {
        return "GEO_ANOMALY_RULE";
    }

    private String extractNetwork(String ip) {
        // Prend les deux premiers octets de l'IP comme identifiant réseau
        String[] parts = ip.split("\\.");
        if (parts.length >= 2) {
            return parts[0] + "." + parts[1];
        }
        return ip;
    }
}