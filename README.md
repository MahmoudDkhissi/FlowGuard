# FlowGuard — Distributed Payment Orchestration & Fraud Detection Engine

> **Projet portfolio — niveau production**
> Stack : Java 21 · Spring Boot 3 · Apache Kafka · PostgreSQL · Redis · Docker · Kubernetes · Resilience4j

---

## 🧠 C'est quoi FlowGuard ? (expliqué à quelqu'un dans la rue)

Imagine que tu achètes quelque chose sur un site e-commerce. Tu cliques sur "Payer". En coulisse, il se passe beaucoup de choses en une fraction de seconde :

1. Le site doit **vérifier que ta carte est valide**
2. Il doit **contacter ta banque** pour autoriser le paiement
3. Il doit **vérifier que ce n'est pas une fraude** (est-ce que c'est bien toi qui paye ? depuis ton pays habituel ? pour un montant normal ?)
4. Si tout est ok, il **confirme la transaction** au marchand
5. Si quelque chose rate, il **annule tout proprement** sans te débiter

Aujourd'hui, dans les grandes plateformes (Amazon, Stripe, PayPal), tout ça est géré par des systèmes ultra-complexes qui traitent des **milliers de paiements par seconde**, tout en garantissant qu'**aucun centime ne se perd** et qu'**aucune fraude ne passe**.

**FlowGuard** est exactement ce système. C'est un moteur qui :
- **Orchestre** chaque étape du paiement entre plusieurs services indépendants
- **Détecte la fraude** en temps réel avant de valider
- **Garantit la cohérence** : soit tout réussit, soit tout est annulé — jamais un état bancal au milieu
- **Résiste aux pannes** : si un service tombe, le système bascule automatiquement sur un autre

---

## 🎯 Objectifs techniques

- Traiter **10 000+ transactions par seconde** sans perte de données
- Détecter la fraude en **< 50ms**
- Garantir une disponibilité de **99.95%**
- Assurer la cohérence transactionnelle distribuée via le **Saga Pattern**
- Audit trail complet et immuable via **Event Sourcing**

---

## 🏗️ Architecture globale

```
┌─────────────────────────────────────────────────────────────────┐
│                    CLIENT (Marchand / API)                      │
│                POST /api/v1/transactions                        │
└────────────────────────┬────────────────────────────────────────┘
                         │ HTTPS
┌────────────────────────▼────────────────────────────────────────┐
│                   API GATEWAY (Kong)                            │
│         Auth JWT · Rate Limiting · TLS · Routing               │
└────┬───────────────────────────────────────────────────────────┘
     │
┌────▼──────────────────┐
│  transaction-service  │  ← Point d'entrée, validation, publication Kafka
└────┬──────────────────┘
     │ Kafka Events
┌────▼──────────────────────────────────────────────────────────┐
│                     KAFKA CLUSTER                             │
│  tx.submitted · tx.fraud-checked · tx.routed · tx.completed  │
│                    tx.failed · tx.compensated                 │
└────┬──────────┬───────────────┬──────────────────────────────┘
     │          │               │
┌────▼───┐ ┌────▼──────┐ ┌──────▼──────────┐
│ fraud  │ │ routing   │ │ saga-           │
│ engine │ │ service   │ │ orchestrator    │
└────┬───┘ └────┬──────┘ └──────┬──────────┘
     │          │               │
┌────▼──────────▼───────────────▼──────────────────────────────┐
│                    PostgreSQL (par service)                   │
│         transactions · saga_state · audit_events             │
└───────────────────────────────────────────────────────────────┘
     │
┌────▼──────────────┐    ┌──────────────────────────┐
│  Redis Cluster    │    │  notification-service     │
│  velocity counters│    │  webhooks marchands       │
│  idempotency keys │    │  alertes équipe fraude    │
└───────────────────┘    └──────────────────────────┘
```

---

## 📦 Structure du projet

```
flowguard/
│
├── docker-compose.yml              ← Lance toute l'infra locale (Kafka, PostgreSQL, Redis, Kong)
├── docker-compose.monitoring.yml   ← Stack monitoring (Prometheus, Grafana, Jaeger)
├── .env.example                    ← Variables d'environnement à copier en .env
├── README.md
│
├── api-gateway/                    ← Configuration Kong (routes, plugins, auth)
│   ├── kong.yml
│   └── Dockerfile
│
├── transaction-service/            ← SERVICE 1 : Point d'entrée des transactions
│   ├── src/
│   │   ├── main/java/com/flowguard/transaction/
│   │   │   ├── TransactionApplication.java
│   │   │   ├── domain/                     ← Entités métier pures (Transaction, Money, MerchantId)
│   │   │   │   ├── model/
│   │   │   │   ├── port/                   ← Interfaces (TransactionRepository, EventPublisher)
│   │   │   │   └── service/                ← Logique métier pure, sans dépendance framework
│   │   │   ├── application/                ← Use cases (SubmitTransactionUseCase, etc.)
│   │   │   ├── infrastructure/             ← Implémentations concrètes
│   │   │   │   ├── persistence/            ← JPA repositories, entités DB
│   │   │   │   ├── kafka/                  ← Producers Kafka
│   │   │   │   └── security/              ← JWT filter, config Spring Security
│   │   │   └── api/                        ← Controllers REST, DTOs, OpenAPI
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/               ← Flyway migrations SQL
│   ├── Dockerfile
│   └── pom.xml
│
├── fraud-engine/                   ← SERVICE 2 : Détection de fraude temps réel
│   ├── src/
│   │   ├── main/java/com/flowguard/fraud/
│   │   │   ├── domain/
│   │   │   │   ├── model/                  ← FraudScore, FraudRule, RiskLevel
│   │   │   │   ├── rules/                  ← Strategy Pattern : VelocityRule, GeoAnomalyRule, DeviceRule
│   │   │   │   └── service/                ← FraudScoringService (orchestration des règles)
│   │   │   ├── infrastructure/
│   │   │   │   ├── kafka/                  ← Consumer tx.submitted, Producer tx.fraud-checked
│   │   │   │   └── redis/                  ← VelocityCounter, GeoCache
│   │   │   └── config/
│   ├── Dockerfile
│   └── pom.xml
│
├── routing-service/                ← SERVICE 3 : Sélection du PSP & appel externe
│   ├── src/
│   │   ├── main/java/com/flowguard/routing/
│   │   │   ├── domain/
│   │   │   │   ├── model/                  ← PSP, RoutingRule, RoutingDecision
│   │   │   │   └── service/                ← RoutingEngine (Strategy : RoundRobin, Priority, Failover)
│   │   │   ├── infrastructure/
│   │   │   │   ├── kafka/                  ← Consumer tx.fraud-checked, Producer tx.routed
│   │   │   │   ├── psp/                    ← Adapters PSP (Stripe, Adyen simulés)
│   │   │   │   └── resilience/             ← Circuit Breaker config Resilience4j
│   │   │   └── config/
│   ├── Dockerfile
│   └── pom.xml
│
├── saga-orchestrator/              ← SERVICE 4 : Coordination distribuée & compensation
│   ├── src/
│   │   ├── main/java/com/flowguard/saga/
│   │   │   ├── domain/
│   │   │   │   ├── model/                  ← SagaInstance, SagaStep, SagaStatus
│   │   │   │   └── service/                ← SagaOrchestrationService (machine à états)
│   │   │   ├── infrastructure/
│   │   │   │   ├── kafka/                  ← Consumer multi-topics, Producer compensation events
│   │   │   │   └── persistence/            ← SagaStateRepository (PostgreSQL)
│   │   │   └── config/
│   ├── Dockerfile
│   └── pom.xml
│
├── notification-service/           ← SERVICE 5 : Webhooks marchands & alertes fraude
│   ├── src/
│   │   ├── main/java/com/flowguard/notification/
│   │   │   ├── domain/
│   │   │   │   └── service/                ← WebhookDispatcher, RetryPolicy
│   │   │   ├── infrastructure/
│   │   │   │   ├── kafka/                  ← Consumer tx.completed / tx.failed
│   │   │   │   └── http/                   ← Webhook HTTP client (retry, backoff)
│   │   │   └── config/
│   ├── Dockerfile
│   └── pom.xml
│
├── audit-service/                  ← SERVICE 6 : Event Sourcing — audit trail immuable
│   ├── src/
│   │   ├── main/java/com/flowguard/audit/
│   │   │   ├── domain/
│   │   │   │   └── model/                  ← AuditEvent (immuable, append-only)
│   │   │   ├── infrastructure/
│   │   │   │   ├── kafka/                  ← Consumer tous les topics tx.*
│   │   │   │   └── persistence/            ← AuditEventRepository (insert-only, jamais update)
│   │   │   └── config/
│   ├── Dockerfile
│   └── pom.xml
│
├── common/                         ← Librairie partagée entre tous les services
│   ├── src/main/java/com/flowguard/common/
│   │   ├── events/                         ← Classes d'événements Kafka (TransactionSubmittedEvent, etc.)
│   │   ├── dto/                            ← DTOs partagés
│   │   └── exception/                      ← Exceptions métier communes
│   └── pom.xml
│
├── infrastructure/                 ← Infrastructure as Code
│   ├── kubernetes/
│   │   ├── namespace.yml
│   │   ├── transaction-service/    ← Deployment, Service, HPA, ConfigMap
│   │   ├── fraud-engine/
│   │   ├── kafka/                  ← Strimzi Kafka operator config
│   │   └── monitoring/             ← Prometheus, Grafana, Jaeger manifests
│   └── terraform/                  ← Provisioning cloud (optionnel)
│       ├── main.tf
│       ├── variables.tf
│       └── outputs.tf
│
├── monitoring/
│   ├── grafana/
│   │   └── dashboards/
│   │       ├── transactions-overview.json  ← Dashboard TPS, latence, taux fraude
│   │       ├── fraud-engine.json
│   │       └── saga-state.json
│   └── prometheus/
│       └── prometheus.yml
│
└── load-tests/
    ├── gatling/                    ← Scénarios de charge (10K TPS)
    │   └── TransactionSimulation.scala
    └── k6/                         ← Smoke tests post-déploiement
        └── smoke.js
```

---

## 🔄 Le Saga Pattern — comment ça marche concrètement

C'est le concept le plus important du projet. Voici ce qui se passe pour **chaque transaction** :

```
ÉTAPE 1 — Soumission
  Client envoie POST /transactions
  → transaction-service valide et publie "tx.submitted" sur Kafka

ÉTAPE 2 — Vérification fraude
  fraud-engine consomme "tx.submitted"
  → Vérifie vitesse (trop de transactions en 1 min ?), localisation, device
  → Publie "tx.fraud-checked" (approved / rejected)

ÉTAPE 3 — Routing PSP
  routing-service consomme "tx.fraud-checked"
  → Sélectionne le meilleur PSP (Stripe, Adyen...)
  → Appelle le PSP avec Circuit Breaker
  → Publie "tx.routed" (success / failure)

ÉTAPE 4 — Confirmation
  saga-orchestrator supervise tout le flow
  → Si tout est OK → publie "tx.completed"
  → Si une étape échoue → déclenche la COMPENSATION

COMPENSATION (si échec) :
  → Annule le débit si déjà effectué
  → Notifie le marchand de l'échec
  → Log dans l'audit trail
  → Publie "tx.compensated"
```

**Pourquoi c'est important :** dans un système distribué, on ne peut pas faire un "rollback" comme avec une base de données classique. Le Saga Pattern garantit qu'on ne reste jamais dans un état incohérent.

---

## 🚨 Le moteur de détection de fraude

Chaque transaction est scorée en temps réel selon 3 règles (Strategy Pattern) :

| Règle | Ce qu'elle vérifie | Donnée utilisée |
|---|---|---|
| **VelocityRule** | Plus de 10 transactions en 1 minute depuis la même carte ? | Redis counter avec TTL 60s |
| **GeoAnomalyRule** | Transaction depuis un pays différent du pays habituel ? | Redis geo cache |
| **DeviceRule** | Device fingerprint inconnu combiné à un montant élevé ? | Redis device store |

Si le score dépasse le seuil → transaction rejetée en **< 50ms**.

---

## ⚡ Circuit Breaker — résistance aux pannes PSP

Chaque appel vers un PSP externe (Stripe, Adyen) est protégé par Resilience4j :

```
État FERMÉ (normal)   → Les appels passent
       ↓ 5 échecs consécutifs
État OUVERT (panne)   → Bascule automatique sur PSP secondaire
       ↓ 30 secondes
État SEMI-OUVERT      → Test : 1 appel passe
       ↓ Succès
État FERMÉ (normal)   → Retour à la normale
```

---

## 🛠️ Stack technique complète

| Couche | Technologie | Pourquoi ce choix |
|---|---|---|
| Language | Java 21 | Virtual Threads pour haute concurrence |
| Framework | Spring Boot 3 | Standard enterprise, intégration Kafka native |
| Messaging | Apache Kafka | Haute volumétrie, persistance des events |
| Base de données | PostgreSQL | ACID, fiable pour les données financières |
| Cache | Redis Cluster | Sub-milliseconde pour les counters fraude |
| Resilience | Resilience4j | Circuit Breaker natif Spring Boot |
| API Gateway | Kong | Rate limiting, auth JWT centralisée |
| Containers | Docker + Kubernetes | Déploiement reproductible, scaling horizontal |
| Monitoring | Prometheus + Grafana | Métriques temps réel, dashboards |
| Tracing | Jaeger + OpenTelemetry | Trace distribuée entre microservices |
| Tests | JUnit 5 + Mockito + Testcontainers | Tests unitaires + intégration réalistes |
| Contract tests | Pact | Garantir la compatibilité entre services |
| Load tests | Gatling | Simuler 10K TPS |
| Migration DB | Flyway | Versioning du schéma SQL |

---

## 🗄️ Modèle de données (par service)

### transaction-service
```sql
CREATE TABLE transactions (
    id              UUID PRIMARY KEY,
    merchant_id     UUID NOT NULL,
    amount          DECIMAL(19,4) NOT NULL,
    currency        VARCHAR(3) NOT NULL,
    status          VARCHAR(20) NOT NULL,  -- SUBMITTED, PROCESSING, COMPLETED, FAILED
    idempotency_key VARCHAR(64) UNIQUE,    -- Évite les doubles charges
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP NOT NULL
);
```

### saga-orchestrator
```sql
CREATE TABLE saga_instances (
    id              UUID PRIMARY KEY,
    transaction_id  UUID NOT NULL,
    current_step    VARCHAR(50) NOT NULL,
    status          VARCHAR(20) NOT NULL,  -- STARTED, COMPLETED, COMPENSATING, COMPENSATED
    context         JSONB,                 -- État courant de la saga
    created_at      TIMESTAMP NOT NULL,
    updated_at      TIMESTAMP NOT NULL
);
```

### audit-service
```sql
CREATE TABLE audit_events (
    id              BIGSERIAL PRIMARY KEY,
    transaction_id  UUID NOT NULL,
    event_type      VARCHAR(50) NOT NULL,
    event_payload   JSONB NOT NULL,
    occurred_at     TIMESTAMP NOT NULL
    -- JAMAIS de UPDATE sur cette table — append only
);
```

---

## 🧪 Stratégie de tests

```
tests/
├── Unitaires (JUnit 5 + Mockito)
│   ├── FraudScoringServiceTest       ← Tester chaque règle en isolation
│   ├── SagaOrchestrationServiceTest  ← Tester toutes les transitions d'état
│   └── RoutingEngineTest             ← Tester les stratégies de routing
│
├── Intégration (Testcontainers)
│   ├── TransactionFlowIT             ← Flow complet submit → complete
│   ├── SagaCompensationIT            ← Flow complet avec échec → compensation
│   └── FraudEngineIT                 ← Règles fraude avec Redis réel
│
├── Contract (Pact)
│   └── TransactionServiceConsumerTest ← Vérifier les contrats Kafka entre services
│
└── Charge (Gatling)
    └── TransactionSimulation         ← 10K TPS pendant 5 minutes
```

**Objectif coverage : ≥ 85%**

---

## 📊 Métriques à monitorer (Grafana)

| Métrique | Seuil d'alerte |
|---|---|
| Transactions par seconde (TPS) | < 8K TPS → alerte |
| Latence P99 bout en bout | > 200ms → alerte |
| Taux de fraude détectée | > 5% → alerte |
| Kafka consumer lag | > 1000 messages → alerte |
| Circuit Breaker état | OPEN → alerte immédiate |
| Saga en état COMPENSATING | > 0 → alerte |
| Erreurs PSP | > 1% → alerte |

---

## 🚀 Lancer le projet en local

### Prérequis
- Docker Desktop installé
- Java 21
- Maven 3.9+

### Démarrage

```bash
# 1. Cloner le repo
git clone https://github.com/MahmoudDkhissi/flowguard.git
cd flowguard

# 2. Copier les variables d'environnement
cp .env.example .env

# 3. Lancer l'infrastructure (Kafka, PostgreSQL, Redis, Kong)
docker-compose up -d

# 4. Lancer le monitoring (Prometheus, Grafana, Jaeger)
docker-compose -f docker-compose.monitoring.yml up -d

# 5. Builder et lancer tous les services
mvn clean package -DskipTests
docker-compose -f docker-compose.services.yml up -d

# 6. Vérifier que tout tourne
docker-compose ps
```

### Tester l'API

```bash
# Soumettre une transaction
curl -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "merchantId": "550e8400-e29b-41d4-a716-446655440000",
    "amount": 99.99,
    "currency": "EUR",
    "cardToken": "tok_visa_test",
    "idempotencyKey": "unique-key-123"
  }'

# Réponse attendue
{
  "transactionId": "...",
  "status": "SUBMITTED",
  "createdAt": "..."
}
```

### Accès aux dashboards

| Service | URL | Credentials |
|---|---|---|
| Grafana | http://localhost:3000 | admin / admin |
| Jaeger | http://localhost:16686 | — |
| Kafka UI | http://localhost:8090 | — |
| Kong Admin | http://localhost:8001 | — |

---

## 📋 Ordre d'implémentation recommandé

Construire dans cet ordre pour avoir quelque chose qui fonctionne à chaque étape :

```
Phase 1 — Fondations (Semaine 1-2)
  ✅ docker-compose.yml avec Kafka + PostgreSQL + Redis
  ✅ Module common/ (events Kafka, DTOs)
  ✅ transaction-service : endpoint POST /transactions + publication Kafka

Phase 2 — Fraude & Routing (Semaine 3-4)
  ✅ fraud-engine : consumer Kafka + règles + Redis counters
  ✅ routing-service : consumer + Circuit Breaker + PSP simulés
  ✅ Flow end-to-end : submit → fraud → route

Phase 3 — Saga & Résilience (Semaine 5-6)
  ✅ saga-orchestrator : machine à états + compensation
  ✅ audit-service : Event Sourcing append-only
  ✅ notification-service : webhooks marchands

Phase 4 — Qualité & Production (Semaine 7-8)
  ✅ Tests Testcontainers pour tous les flows
  ✅ Contract tests Pact
  ✅ Dashboards Grafana
  ✅ Load tests Gatling (10K TPS)
  ✅ Déploiement Kubernetes (manifests)
  ✅ README final + documentation OpenAPI
```

---

## 📌 Concepts Software Engineering implémentés

| Concept | Où | Pourquoi |
|---|---|---|
| **Saga Pattern** | saga-orchestrator | Cohérence transactionnelle distribuée sans 2PC |
| **Event Sourcing** | audit-service | Audit trail immuable, replay possible |
| **CQRS** | analytics read vs transaction write | Séparation lecture/écriture pour la performance |
| **Hexagonal Architecture** | Chaque service | Domain pur, adapters interchangeables |
| **Strategy Pattern** | fraud-engine/rules | Règles de fraude extensibles sans modification |
| **Circuit Breaker** | routing-service | Résilience face aux PSPs instables |
| **Outbox Pattern** | transaction-service | Garantie d'envoi Kafka transactionnel |
| **Idempotency** | transaction-service | Éviter les doubles charges |
| **DDD** | Tous les services | Bounded contexts alignés sur le métier |
| **SOLID** | Tous les services | Maintenabilité et extensibilité |

---

## 📄 Licence

MIT — Projet portfolio open source.
