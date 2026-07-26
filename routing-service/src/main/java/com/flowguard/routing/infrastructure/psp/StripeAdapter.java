package com.flowguard.routing.infrastructure.psp;

import com.flowguard.common.events.RoutingRequestedEvent;
import com.flowguard.routing.domain.model.RoutingDecision;
import com.flowguard.routing.domain.port.PspPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.UUID;

/**
 * Simule l'appel à l'API Stripe.
 * En production : tu remplacerais le contenu de charge()
 * par un vrai appel HTTP à l'API Stripe.
 *
 * @CircuitBreaker :
 * - name = "STRIPE" → correspond à la config dans application.yml
 * - fallbackMethod → méthode appelée si le CB est OUVERT
 *   ou si une exception est levée
 */
@Slf4j
@Component
public class StripeAdapter implements PspPort {

    private final Random random = new Random();

    @Override
    public String getPspName() {
        return "STRIPE";
    }

    @Override
    @CircuitBreaker(name = "STRIPE", fallbackMethod = "fallback")
    public RoutingDecision charge(RoutingRequestedEvent event) {
        // Simule un délai réseau (50-200ms)
        simulateNetworkDelay();

        // Simule 95% de succès, 5% d'échec
        if (random.nextDouble() < 0.95) {
            return RoutingDecision.success(
                    event.getTransactionId(),
                    "STRIPE",
                    "stripe_" + UUID.randomUUID().toString().substring(0, 8)
            );
        }

        // Simule un échec PSP → déclenche le Circuit Breaker
        throw new RuntimeException("Stripe: insufficient funds");
    }

    /**
     * Fallback appelé quand :
     * - Le Circuit Breaker est OUVERT
     * - Une exception est levée dans charge()
     *
     * Le fallback DOIT avoir la même signature que la méthode
     * principale + un paramètre Exception en plus.
     */
    public RoutingDecision fallback(
            RoutingRequestedEvent event,
            Exception ex
    ) {
        log.warn("Stripe Circuit Breaker actif: {}", ex.getMessage());
        return RoutingDecision.failure(
                event.getTransactionId(),
                "STRIPE",
                "Stripe indisponible: " + ex.getMessage()
        );
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(50 + random.nextInt(150));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}