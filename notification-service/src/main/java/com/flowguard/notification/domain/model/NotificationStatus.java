package com.flowguard.notification.domain.model;

public enum NotificationStatus {
    PENDING,    // Créée, pas encore envoyée
    SENT,       // Webhook envoyé avec succès
    FAILED,     // Dernier essai échoué, va réessayer
    EXHAUSTED   // Tous les retries épuisés → intervention manuelle
}