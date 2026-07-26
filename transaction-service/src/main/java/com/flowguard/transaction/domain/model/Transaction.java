package com.flowguard.transaction.domain.model;

import com.flowguard.common.enums.TransactionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * L'objet métier Transaction — le cœur du domain.
 * Cette classe ne connaît ni Spring, ni JPA, ni Kafka.
 * Elle contient uniquement les règles métier.
 */
@Getter
@Builder
public class Transaction {

    private final UUID id;
    private final UUID merchantId;
    private final BigDecimal amount;
    private final String currency;
    private TransactionStatus status;
    private final String cardToken;
    private final String idempotencyKey;
    private final String clientIp;
    private final String deviceFingerprint;
    private final LocalDateTime createdAt;


    /**
     * Règle métier : une transaction ne peut être soumise
     * que si le montant est positif et la devise valide.
     * Cette validation est dans le domain, pas dans le controller.
     */
    public static Transaction create(
            UUID merchantId,
            BigDecimal amount,
            String currency,
            String cardToken,
            String idempotencyKey,
            String clientIp,
            String deviceFingerprint
    ) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant doit être positif");
        }
        if (currency == null || currency.length() != 3) {
            throw new IllegalArgumentException("Devise invalide — format ISO 4217 requis (ex: EUR)");
        }

        return Transaction.builder()
                .id(UUID.randomUUID())
                .merchantId(merchantId)
                .amount(amount)
                .currency(currency.toUpperCase())
                .status(TransactionStatus.SUBMITTED)
                .cardToken(cardToken)
                .idempotencyKey(idempotencyKey)
                .clientIp(clientIp)
                .deviceFingerprint(deviceFingerprint)
                .createdAt(LocalDateTime.now())
                .build();
    }
}