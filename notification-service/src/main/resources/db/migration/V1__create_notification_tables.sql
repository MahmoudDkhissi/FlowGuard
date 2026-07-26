CREATE TABLE notifications (
                               id                  UUID            PRIMARY KEY,
                               transaction_id      UUID            NOT NULL,
                               merchant_id         UUID            NOT NULL,

    -- Type de notification
                               notification_type   VARCHAR(30)     NOT NULL,
    -- PAYMENT_SUCCESS, PAYMENT_FAILED, PAYMENT_COMPENSATED

    -- Statut d'envoi du webhook
                               status              VARCHAR(20)     NOT NULL,
    -- PENDING, SENT, FAILED, EXHAUSTED

    -- Payload JSON envoyé au marchand
                               payload             TEXT            NOT NULL,

    -- URL webhook du marchand
                               webhook_url         VARCHAR(500),

    -- Nombre de tentatives effectuées
                               attempt_count       INTEGER         NOT NULL DEFAULT 0,

    -- Réponse HTTP du marchand (pour le debugging)
                               last_response_code  INTEGER,
                               last_response_body  TEXT,

                               created_at          TIMESTAMP       NOT NULL DEFAULT NOW(),
                               sent_at             TIMESTAMP,
                               updated_at          TIMESTAMP       NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_transaction_id
    ON notifications(transaction_id);

CREATE INDEX idx_notifications_status
    ON notifications(status);

CREATE INDEX idx_notifications_merchant_id
    ON notifications(merchant_id);