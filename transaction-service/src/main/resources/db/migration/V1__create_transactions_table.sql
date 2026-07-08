-- V1__create_transactions_table.sql

CREATE TABLE transactions (
                              id                  UUID            PRIMARY KEY,

                              merchant_id         UUID            NOT NULL,

    -- DECIMAL(19,4) : 19 chiffres au total, 4 après la virgule
    -- Supporte jusqu'à 999 999 999 999 999,9999 €
    -- BigDecimal en Java ↔ DECIMAL en SQL
                              amount              DECIMAL(19,4)   NOT NULL,

                              currency            VARCHAR(3)      NOT NULL,

                              status              VARCHAR(20)     NOT NULL,

    -- Le token de carte, jamais le vrai numéro (PCI-DSS)
                              card_token          VARCHAR(255)    NOT NULL,

    -- Clé d'idempotence : UNIQUE garantit qu'on ne traite
    -- pas deux fois la même transaction même si le client
    -- renvoie la requête (timeout réseau par exemple)
                              idempotency_key     VARCHAR(64)     UNIQUE NOT NULL,

                              client_ip           VARCHAR(45),    -- IPv4 ou IPv6

                              device_fingerprint  VARCHAR(255),

                              created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
                              updated_at          TIMESTAMP       NOT NULL DEFAULT NOW()
);

-- Index sur merchant_id : le dashboard marchand filtre par merchant
CREATE INDEX idx_transactions_merchant_id ON transactions(merchant_id);

-- Index sur status : les requêtes "toutes les transactions PENDING"
CREATE INDEX idx_transactions_status ON transactions(status);

-- Index sur created_at : les requêtes chronologiques
CREATE INDEX idx_transactions_created_at ON transactions(created_at DESC);