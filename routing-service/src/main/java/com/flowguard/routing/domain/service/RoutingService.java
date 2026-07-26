package com.flowguard.routing.domain.service;

import com.flowguard.common.events.RoutingRequestedEvent;
import com.flowguard.routing.domain.model.Psp;
import com.flowguard.routing.domain.model.RoutingDecision;
import com.flowguard.routing.domain.port.PspPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestre la sélection du PSP et l'appel.
 *
 * Strategy Pattern :
 * Les PSPs sont triés par priorité. On essaie le premier.
 * Si le Circuit Breaker est OUVERT sur ce PSP (trop d'échecs),
 * on passe automatiquement au suivant — fallback transparent.
 */
@Slf4j
@Service
public class RoutingService {

    // Map PSP name → adapter concret
    private final Map<String, PspPort> pspAdapters;

    // Liste des PSPs triés par priorité
    private final List<Psp> psps;

    public RoutingService(
            List<PspPort> pspPorts,
            List<Psp> psps
    ) {
        // Convertit la liste en Map pour accès rapide par nom
        this.pspAdapters = pspPorts.stream()
                .collect(Collectors.toMap(PspPort::getPspName, Function.identity()));
        // Trie par priorité (1 en premier)
        this.psps = psps.stream()
                .sorted(Comparator.comparingInt(Psp::getPriority))
                .toList();
    }

    /**
     * Tente le routing sur les PSPs dans l'ordre de priorité.
     * Si un PSP échoue ou est indisponible (CB ouvert) → essaie le suivant.
     * Si tous les PSPs échouent → retourne un échec.
     */
    public RoutingDecision route(RoutingRequestedEvent event) {
        log.info("Routing transaction: {} montant: {} {}",
                event.getTransactionId(),
                event.getAmount(),
                event.getCurrency());

        for (Psp psp : psps) {
            PspPort adapter = pspAdapters.get(psp.getName());

            if (adapter == null) {
                log.warn("Adapter introuvable pour PSP: {}", psp.getName());
                continue;
            }

            try {
                log.info("Tentative sur PSP: {}", psp.getName());
                RoutingDecision decision = adapter.charge(event);

                if (decision.isSuccess()) {
                    log.info("Succès sur PSP: {} ref: {}",
                            psp.getName(), decision.getPspReference());
                    return decision;
                }

                log.warn("Échec sur PSP: {} → essaie le suivant", psp.getName());

            } catch (Exception e) {
                // Circuit Breaker ouvert ou autre erreur
                // → on log et on passe au PSP suivant
                log.warn("PSP {} indisponible ({}): {}",
                        psp.getName(), e.getClass().getSimpleName(), e.getMessage());
            }
        }

        // Tous les PSPs ont échoué
        log.error("Tous les PSPs ont échoué pour: {}", event.getTransactionId());
        return RoutingDecision.failure(
                event.getTransactionId(),
                "ALL_PSPS",
                "Tous les PSPs sont indisponibles"
        );
    }
}