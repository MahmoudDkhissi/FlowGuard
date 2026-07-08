package com.flowguard.transaction.api.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class SubmitTransactionRequest {

    @NotNull(message = "merchantId obligatoire")
    private UUID merchantId;

    @NotNull(message = "amount obligatoire")
    @DecimalMin(value = "0.01", message = "Le montant doit être > 0")
    private BigDecimal amount;

    @NotBlank(message = "currency obligatoire")
    @Size(min = 3, max = 3, message = "Devise au format ISO 4217 (ex: EUR)")
    private String currency;

    @NotBlank(message = "cardToken obligatoire")
    private String cardToken;

    @NotBlank(message = "idempotencyKey obligatoire")
    @Size(max = 64)
    private String idempotencyKey;

    private String clientIp;
    private String deviceFingerprint;
}