package com.flowguard.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Publié par le routing-service après tentative de paiement PSP.
 * Consommé par le saga-orchestrator.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutingResultEvent {
    private UUID transactionId;
    private boolean success;
    private String pspReference;    // référence du PSP si succès
    private String failureReason;   // raison si échec
    private LocalDateTime processedAt;
}