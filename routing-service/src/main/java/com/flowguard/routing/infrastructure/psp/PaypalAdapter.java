package com.flowguard.routing.infrastructure.psp;

import com.flowguard.common.events.RoutingRequestedEvent;
import com.flowguard.routing.domain.model.RoutingDecision;
import com.flowguard.routing.domain.port.PspPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.UUID;

@Slf4j
@Component
public class PaypalAdapter implements PspPort {

    private final Random random = new Random();

    @Override
    public String getPspName() {
        return "PAYPAL";
    }

    @Override
    @CircuitBreaker(name = "PAYPAL", fallbackMethod = "fallback")
    public RoutingDecision charge(RoutingRequestedEvent event) {
        simulateNetworkDelay();

        if (random.nextDouble() < 0.85) {
            return RoutingDecision.success(
                    event.getTransactionId(),
                    "PAYPAL",
                    "paypal_" + UUID.randomUUID().toString().substring(0, 8)
            );
        }

        throw new RuntimeException("PayPal: account restricted");
    }

    public RoutingDecision fallback(RoutingRequestedEvent event, Exception ex) {
        log.warn("PayPal Circuit Breaker actif: {}", ex.getMessage());
        return RoutingDecision.failure(
                event.getTransactionId(),
                "PAYPAL",
                "PayPal indisponible: " + ex.getMessage()
        );
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(100 + new Random().nextInt(250));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}