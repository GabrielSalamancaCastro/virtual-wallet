
CREATE TABLE idempotency_keys (
                                  idempotency_key  VARCHAR(255) PRIMARY KEY,
                                  request_hash     VARCHAR(64)  NOT NULL,
                                  response_status  INT,
                                  response_body    JSONB,
                                  locked_at        TIMESTAMPTZ,
                                  completed_at     TIMESTAMPTZ,
                                  expires_at       TIMESTAMPTZ  NOT NULL,
                                  created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_idempotency_expires ON idempotency_keys(expires_at);