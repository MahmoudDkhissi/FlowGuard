package com.flowguard.transaction.api.dto;

import com.flowguard.common.enums.TransactionStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class TransactionResponse {
    private UUID transactionId;
    private TransactionStatus status;
    private BigDecimal amount;
    private String currency;
    private LocalDateTime submittedAt;
    private String message;
}