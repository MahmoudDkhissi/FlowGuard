package com.flowguard.notification.infrastructure.webhook;

import com.flowguard.notification.domain.model.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Envoie les webhooks HTTP aux marchands.
 *
 * Pattern Retry avec backoff exponentiel :
 * Tentative 1 → immédiat
 * Tentative 2 → attend 1 seconde
 * Tentative 3 → attend 2 secondes
 *
 * Pourquoi backoff exponentiel ?
 * Si le serveur du marchand est surchargé,
 * le bombarder immédiatement aggrave la situation.
 * On lui laisse le temps de récupérer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookDispatcher {

    private final RestTemplate restTemplate;

    public void dispatch(Notification notification, int maxRetries) {
        while (notification.canRetry(maxRetries)) {
            try {
                log.info("Envoi webhook — tentative {} pour transaction: {}",
                        notification.getAttemptCount() + 1,
                        notification.getTransactionId());

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                // Signature HMAC en production pour vérifier l'authenticité
                // headers.set("X-FlowGuard-Signature", computeHmac(payload));

                HttpEntity<String> request = new HttpEntity<>(
                        notification.getPayload(), headers
                );

                ResponseEntity<String> response = restTemplate.postForEntity(
                        notification.getWebhookUrl(),
                        request,
                        String.class
                );

                if (response.getStatusCode().is2xxSuccessful()) {
                    notification.markAsSent(
                            response.getStatusCode().value(),
                            response.getBody()
                    );
                    log.info("Webhook envoyé avec succès — transaction: {}",
                            notification.getTransactionId());
                    return; // Succès → on arrête

                } else {
                    // Le marchand a répondu mais avec une erreur (4xx, 5xx)
                    notification.markAsFailed(
                            response.getStatusCode().value(),
                            response.getBody()
                    );
                    log.warn("Webhook rejeté par le marchand — code: {} transaction: {}",
                            response.getStatusCode().value(),
                            notification.getTransactionId());
                }

            } catch (Exception e) {
                // Timeout, connexion refusée, DNS introuvable...
                notification.markAsFailed(0, e.getMessage());
                log.warn("Webhook échoué — tentative: {} erreur: {} transaction: {}",
                        notification.getAttemptCount(),
                        e.getMessage(),
                        notification.getTransactionId());
            }

            // Backoff exponentiel avant le prochain retry
            applyBackoff(notification.getAttemptCount());
        }

        // Tous les retries épuisés
        notification.markAsExhausted();
        log.error("Webhook exhausted après {} tentatives — transaction: {}",
                maxRetries, notification.getTransactionId());
        // En production : envoie une alerte à l'équipe ops
        // alertService.sendAlert("Webhook exhausted", notification);
    }

    private void applyBackoff(int attempt) {
        try {
            // 1s, 2s, 4s... (exponentiel)
            long waitMs = (long) Math.pow(2, attempt - 1) * 1000;
            log.debug("Backoff: {}ms avant prochain retry", waitMs);
            Thread.sleep(waitMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}