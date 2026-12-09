-- Phase 2: event sourcing + CQRS.
-- The Phase 1 current-state table is retired; balance now lives in the event log.
DROP TABLE IF EXISTS accounts;

-- Write side: append-only event log (the source of truth).
CREATE TABLE account_events (
    id          BIGSERIAL    PRIMARY KEY,
    account_id  UUID         NOT NULL,
    sequence    INT          NOT NULL,
    event_type  VARCHAR(64)  NOT NULL,
    payload     TEXT         NOT NULL,
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_account_sequence UNIQUE (account_id, sequence)
);
CREATE INDEX idx_account_events_account ON account_events (account_id, sequence);

-- Read side: the projected current-balance view (CQRS), kept up to date from Kafka.
CREATE TABLE account_view (
    account_id    UUID          PRIMARY KEY,
    owner_name    VARCHAR(120)  NOT NULL,
    balance       NUMERIC(19,2) NOT NULL,
    currency      VARCHAR(3)    NOT NULL,
    last_sequence INT           NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
