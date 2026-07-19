package com.flowguard.common.events;

import com.flowguard.common.enums.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Publié par le saga-orchestrator quand la saga se termine.
 * Consommé par le notification-service et l'audit-service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionCompletedEvent {
    private UUID transactionId;
    private UUID merchantId;
    private BigDecimal amount;
    private String currency;
    private TransactionStatus finalStatus;  // COMPLETED, FAILED ou COMPENSATED
    private String failureReason;           // null si COMPLETED
    private LocalDateTime completedAt;
}