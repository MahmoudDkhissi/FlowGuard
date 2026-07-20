package com.flowguard.routing.domain.model;

import lombok.Builder;
import lombok.Getter;

/**
 * Représente un Payment Service Provider.
 * Contient le nom, la priorité de sélection
 * et le taux de succès simulé.
 */
@Getter
@Builder
public class Psp {
    private final String name;
    private final int priority;      // 1 = priorité maximale
    private final double successRate; // 0.0 à 1.0
}