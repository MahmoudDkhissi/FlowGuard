package com.flowguard.routing.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

/**
 * Résultat d'une décision de routing.
 * Contient le PSP sélectionné et le résultat de l'appel.
 */
@Getter
@Builder
public class RoutingDecision {
    private final UUID transactionId;
    private final String selectedPsp;
    private final boolean success;
    private final String pspReference;   // référence PSP si succès
    private final String failureReason;  // raison si échec

    public static RoutingDecision success(
            UUID transactionId,
            String psp,
            String reference
    ) {
        return RoutingDecision.builder()
                .transactionId(transactionId)
                .selectedPsp(psp)
                .success(true)
                .pspReference(reference)
                .build();
    }

    public static RoutingDecision failure(
            UUID transactionId,
            String psp,
            String reason
    ) {
        return RoutingDecision.builder()
                .transactionId(transactionId)
                .selectedPsp(psp)
                .success(false)
                .failureReason(reason)
                .build();
    }
}