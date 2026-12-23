-- Users
CREATE TABLE users (
                       id              UUID PRIMARY KEY,
                       email           VARCHAR(255) NOT NULL,
                       phone           VARCHAR(20)  NOT NULL,
                       full_name       VARCHAR(255) NOT NULL,
                       document_type   VARCHAR(10)  NOT NULL,
                       document_number VARCHAR(50)  NOT NULL,
                       status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                       created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       CONSTRAINT uq_users_email UNIQUE (email),
                       CONSTRAINT uq_users_phone UNIQUE (phone),
                       CONSTRAINT uq_users_document UNIQUE (document_type, document_number)
);

-- Wallets
CREATE TABLE wallets (
                         id              UUID PRIMARY KEY,
                         user_id         UUID NOT NULL REFERENCES users(id),
                         wallet_number   TEXT NOT NULL,
                         currency        VARCHAR(3) NOT NULL,
                         balance         NUMERIC(19,4) NOT NULL DEFAULT 0,
                         status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                         version         BIGINT NOT NULL DEFAULT 0,
                         created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                         updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                         CONSTRAINT uq_wallets_number UNIQUE (wallet_number),
                         CONSTRAINT chk_wallets_balance_non_negative CHECK (balance >= 0)
);
CREATE INDEX idx_wallets_user ON wallets(user_id);

-- Transfers
CREATE TABLE transfers (
                           id                  UUID PRIMARY KEY,
                           idempotency_key     VARCHAR(255),
                           sender_wallet_id    UUID NOT NULL REFERENCES wallets(id),
                           receiver_wallet_id  UUID NOT NULL REFERENCES wallets(id),
                           amount              NUMERIC(19,4) NOT NULL,
                           currency            VARCHAR(3) NOT NULL,
                           description         VARCHAR(255),
                           status              VARCHAR(30) NOT NULL,
                           bank_reference      VARCHAR(100),
                           failure_reason      VARCHAR(255),
                           created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
                           updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
                           CONSTRAINT chk_transfers_amount_positive CHECK (amount > 0),
                           CONSTRAINT chk_transfers_no_self CHECK (sender_wallet_id <> receiver_wallet_id)
);
CREATE INDEX idx_transfers_sender   ON transfers(sender_wallet_id, created_at DESC);
CREATE INDEX idx_transfers_receiver ON transfers(receiver_wallet_id, created_at DESC);
CREATE INDEX idx_transfers_status   ON transfers(status);

-- Ledger entries (append-only audit)
CREATE TABLE ledger_entries (
                                id              BIGSERIAL PRIMARY KEY,
                                transfer_id     UUID NOT NULL REFERENCES transfers(id),
                                wallet_id       UUID NOT NULL REFERENCES wallets(id),
                                entry_type      VARCHAR(10) NOT NULL,
                                amount          NUMERIC(19,4) NOT NULL,
                                balance_after   NUMERIC(19,4) NOT NULL,
                                created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                                CONSTRAINT chk_ledger_entry_type CHECK (entry_type IN ('DEBIT','CREDIT')),
                                CONSTRAINT chk_ledger_amount_positive CHECK (amount > 0)
);
CREATE INDEX idx_ledger_wallet ON ledger_entries(wallet_id, created_at DESC);
CREATE INDEX idx_ledger_transfer ON ledger_entries(transfer_id);