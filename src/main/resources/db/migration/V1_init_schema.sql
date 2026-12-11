-- =====================================================
-- V1: Esquema inicial Virtual Wallet
-- =====================================================

-- ---------- Users ----------
CREATE TABLE users (
                       id              BIGSERIAL PRIMARY KEY,
                       document_type   VARCHAR(20)  NOT NULL,
                       document_number VARCHAR(50)  NOT NULL,
                       full_name       VARCHAR(200) NOT NULL,
                       kyc_status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                       created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                       CONSTRAINT uq_users_document UNIQUE (document_type, document_number)
);

-- ---------- Keys (llaves) ----------
CREATE TABLE wallet_keys (
                             id          BIGSERIAL PRIMARY KEY,
                             user_id     BIGINT       NOT NULL REFERENCES users(id),
                             key_type    VARCHAR(20)  NOT NULL,   -- PHONE | EMAIL | DOCUMENT | QR
                             key_value   VARCHAR(100) NOT NULL,
                             status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                             created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                             CONSTRAINT uq_wallet_keys_type_value UNIQUE (key_type, key_value)
);

CREATE INDEX idx_wallet_keys_user ON wallet_keys(user_id);

-- ---------- Accounts (wallet + saldo caché) ----------
CREATE TABLE accounts (
                          id              BIGSERIAL PRIMARY KEY,
                          user_id         BIGINT       NOT NULL REFERENCES users(id),
                          psp_id          VARCHAR(50)  NOT NULL,
                          currency        VARCHAR(3)   NOT NULL DEFAULT 'COP',
                          balance_minor   BIGINT       NOT NULL DEFAULT 0,
                          version         BIGINT       NOT NULL DEFAULT 0,   -- optimistic locking
                          created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                          updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                          CONSTRAINT uq_accounts_user_currency UNIQUE (user_id, currency),
                          CONSTRAINT chk_balance_non_negative CHECK (balance_minor >= 0)
);

CREATE INDEX idx_accounts_psp ON accounts(psp_id);

-- ---------- Transactions ----------
CREATE TABLE transactions (
                              id              BIGSERIAL PRIMARY KEY,
                              external_id     UUID         NOT NULL,
                              idempotency_key VARCHAR(100) NOT NULL,
                              status          VARCHAR(20)  NOT NULL,   -- PENDING | COMMITTED | FAILED | REVERSED
                              created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                              committed_at    TIMESTAMPTZ,
                              CONSTRAINT uq_transactions_external UNIQUE (external_id),
                              CONSTRAINT uq_transactions_idempotency UNIQUE (idempotency_key)
);

CREATE INDEX idx_transactions_status ON transactions(status);
CREATE INDEX idx_transactions_created ON transactions(created_at);

-- ---------- Ledger entries (append-only) ----------
CREATE TABLE ledger_entries (
                                id              BIGSERIAL PRIMARY KEY,
                                transaction_id  BIGINT      NOT NULL REFERENCES transactions(id),
                                account_id      BIGINT      NOT NULL REFERENCES accounts(id),
                                direction       VARCHAR(10) NOT NULL,   -- DEBIT | CREDIT
                                amount_minor    BIGINT      NOT NULL,
                                currency        VARCHAR(3)  NOT NULL,
                                created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                CONSTRAINT chk_ledger_amount_positive CHECK (amount_minor > 0),
                                CONSTRAINT chk_ledger_direction CHECK (direction IN ('DEBIT', 'CREDIT'))
);

CREATE INDEX idx_ledger_transaction ON ledger_entries(transaction_id);
CREATE INDEX idx_ledger_account ON ledger_entries(account_id);
CREATE INDEX idx_ledger_created ON ledger_entries(created_at);

-- ---------- Outbox events ----------
CREATE TABLE outbox_events (
                               id              BIGSERIAL PRIMARY KEY,
                               aggregate_id    VARCHAR(100) NOT NULL,
                               event_type      VARCHAR(100) NOT NULL,
                               payload         JSONB        NOT NULL,
                               status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',  -- PENDING | PUBLISHED | FAILED
                               retry_count     INT          NOT NULL DEFAULT 0,
                               created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
                               published_at    TIMESTAMPTZ,
                               CONSTRAINT chk_outbox_status CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

CREATE INDEX idx_outbox_status_created ON outbox_events(status, created_at)
    WHERE status = 'PENDING';

-- ---------- Processed events (idempotencia consumidores) ----------
CREATE TABLE processed_events (
                                  id          BIGSERIAL PRIMARY KEY,
                                  event_id    UUID         NOT NULL,
                                  consumer    VARCHAR(100) NOT NULL,
                                  processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  CONSTRAINT uq_processed_events UNIQUE (event_id, consumer)
);

CREATE INDEX idx_processed_events_processed_at ON processed_events(processed_at);