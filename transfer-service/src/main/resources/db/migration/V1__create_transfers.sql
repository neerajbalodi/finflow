CREATE TABLE transfers (
    id             UUID          PRIMARY KEY,
    from_account   UUID          NOT NULL,
    to_account     UUID          NOT NULL,
    amount         NUMERIC(19,2) NOT NULL,
    currency       VARCHAR(3)    NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    failure_reason VARCHAR(255),
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    completed_at   TIMESTAMPTZ
);
CREATE INDEX idx_transfers_from ON transfers (from_account);
CREATE INDEX idx_transfers_to   ON transfers (to_account);
