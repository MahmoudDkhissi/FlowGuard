package com.flowguard.routing.infrastructure.config;

import com.flowguard.routing.domain.model.Psp;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Lit la configuration des PSPs depuis application.yml
 * et crée les beans Psp injectables dans le domain.
 *
 * @ConfigurationProperties mappe automatiquement :
 * routing.psps[0].name → psp.getName()
 * routing.psps[0].priority → psp.getPriority()
 * etc.
 */
@Configuration
public class PspConfig {

    @Bean
    @ConfigurationProperties(prefix = "routing")
    public PspProperties pspProperties() {
        return new PspProperties();
    }

    @Bean
    public List<Psp> psps(PspProperties properties) {
        return properties.getPsps().stream()
                .map(p -> Psp.builder()
                        .name(p.getName())
                        .priority(p.getPriority())
                        .successRate(p.getSuccessRate())
                        .build())
                .toList();
    }

    // Classe interne pour mapper le YAML
    public static class PspProperties {
        private List<PspDefinition> psps;

        public List<PspDefinition> getPsps() { return psps; }
        public void setPsps(List<PspDefinition> psps) { this.psps = psps; }

        public static class PspDefinition {
            private String name;
            private int priority;
            private double successRate;

            public String getName() { return name; }
            public void setName(String name) { this.name = name; }
            public int getPriority() { return priority; }
            public void setPriority(int priority) { this.priority = priority; }
            public double getSuccessRate() { return successRate; }
            public void setSuccessRate(double successRate) { this.successRate = successRate; }
        }
    }
}