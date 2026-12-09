CREATE TABLE ledger_entries (
    id          BIGSERIAL     PRIMARY KEY,
    transfer_id UUID          NOT NULL,
    account_id  UUID          NOT NULL,
    direction   VARCHAR(6)    NOT NULL,
    amount      NUMERIC(19,2) NOT NULL,
    currency    VARCHAR(3)    NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_ledger_transfer_direction UNIQUE (transfer_id, direction)
);
CREATE INDEX idx_ledger_account  ON ledger_entries (account_id);
CREATE INDEX idx_ledger_transfer ON ledger_entries (transfer_id);
