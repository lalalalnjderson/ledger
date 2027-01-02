CREATE TABLE transfers (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(20) NOT NULL,
    from_account_id UUID REFERENCES accounts (id),
    to_account_id UUID NOT NULL REFERENCES accounts (id),
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    reference VARCHAR(140),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (from_account_id IS NULL OR from_account_id <> to_account_id)
);

CREATE TABLE ledger_entries (
    id UUID PRIMARY KEY,
    transfer_id UUID NOT NULL REFERENCES transfers (id),
    account_id UUID NOT NULL REFERENCES accounts (id),
    direction VARCHAR(10) NOT NULL,
    amount_minor BIGINT NOT NULL CHECK (amount_minor > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_ledger_entries_account_id ON ledger_entries (account_id, created_at);