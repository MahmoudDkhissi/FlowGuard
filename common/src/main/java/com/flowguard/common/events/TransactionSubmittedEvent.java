package com.flowguard.common.events;

import com.flowguard.common.enums.TransactionStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement publié sur Kafka quand une transaction est soumise.

 * Pourquoi BigDecimal pour amount et pas double ?
 * double est imprécis pour les calculs financiers.
 * double: 0.1 + 0.2 = 0.30000000000000004 ← inacceptable en finance
 * BigDecimal: 0.1 + 0.2 = 0.3 exactement

 * Pourquoi UUID pour les IDs ?
 * UUID est généré côté client sans coordination avec la DB.
 * Pas de séquence centralisée = pas de bottleneck à 10K TPS.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionSubmittedEvent {

    // Identifiant unique de la transaction
    private UUID transactionId;

    // Identifiant du marchand qui soumet la transaction
    private UUID merchantId;

    // Montant exact — BigDecimal obligatoire en finance
    private BigDecimal amount;

    // Devise ISO 4217 : "EUR", "USD", "GBP"...
    private String currency;

    // Token de la carte (jamais le numéro réel — conformité PCI-DSS)
    private String cardToken;

    // Clé d'idempotence : si le client envoie deux fois la même
    // requête (timeout réseau), on ne débite pas deux fois
    private String idempotencyKey;

    // IP du client — utilisée par le fraud-engine (geo-anomaly)
    private String clientIp;

    // Device fingerprint — utilisé par le fraud-engine
    private String deviceFingerprint;

    // Statut initial — toujours SUBMITTED à la création
    private TransactionStatus status;

    // Timestamp de soumission
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime submittedAt;
}