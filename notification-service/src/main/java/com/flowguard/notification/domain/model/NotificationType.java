package com.flowguard.notification.domain.model;

public enum NotificationType {
    PAYMENT_SUCCESS,      // Transaction complétée
    PAYMENT_FAILED,       // Transaction échouée
    PAYMENT_COMPENSATED   // Remboursement initié
}