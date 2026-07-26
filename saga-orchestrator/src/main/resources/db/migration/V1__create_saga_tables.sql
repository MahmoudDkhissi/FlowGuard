-- Table principale des instances de Saga
-- Une ligne par transaction — trace tout le cycle de vie
CREATE TABLE saga_instances (
                                id                  UUID            PRIMARY KEY,
                                transaction_id      UUID            NOT NULL UNIQUE,
                                merchant_id         UUID            NOT NULL,
                                amount              DECIMAL(19,4)   NOT NULL,
                                currency            VARCHAR(3)      NOT NULL,
                                card_token          VARCHAR(255)    NOT NULL,

    -- Étape courante de la saga
                                current_step        VARCHAR(50)     NOT NULL,

    -- Statut global
    -- STARTED → EN_COURS → COMPLETED / FAILED / COMPENSATING → COMPENSATED
                                status              VARCHAR(20)     NOT NULL,

    -- Raison de l'échec si status = FAILED
                                failure_reason      VARCHAR(500),

                                created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
                                updated_at          TIMESTAMP       NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_saga_transaction_id ON saga_instances(transaction_id);
CREATE INDEX idx_saga_status ON saga_instances(status);