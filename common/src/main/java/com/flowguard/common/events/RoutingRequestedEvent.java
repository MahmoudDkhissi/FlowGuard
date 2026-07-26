package com.flowguard.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Publié par le saga-orchestrator vers le routing-service.
 * Demande au routing-service de contacter un PSP.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutingRequestedEvent {
    private UUID transactionId;
    private UUID merchantId;
    private BigDecimal amount;
    private String currency;
    private String cardToken;
    private LocalDateTime requestedAt;
}