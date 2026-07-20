package com.flowguard.routing.domain.port;

import com.flowguard.routing.domain.model.RoutingDecision;
import com.flowguard.common.events.RoutingRequestedEvent;

/**
 * Interface que chaque adapter PSP doit implémenter.
 * Le domain ne connaît pas Stripe, Adyen ou PayPal — seulement ce port.
 */
public interface PspPort {
    String getPspName();
    RoutingDecision charge(RoutingRequestedEvent event);
}