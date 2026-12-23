CREATE TABLE issues (
 id BIGSERIAL PRIMARY KEY,
 title VARCHAR(160) NOT NULL,
 description TEXT NOT NULL,
 status VARCHAR(24) NOT NULL CHECK (status IN ('OPEN','IN_PROGRESS','RESOLVED','CLOSED')),
 priority VARCHAR(16) NOT NULL CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
 created_at TIMESTAMPTZ NOT NULL,
 updated_at TIMESTAMPTZ NOT NULL,
 version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_issues_status_created ON issues(status, created_at DESC);
CREATE TABLE idempotency_records (
 id BIGSERIAL PRIMARY KEY,
 idempotency_key VARCHAR(128) NOT NULL UNIQUE,
 request_fingerprint VARCHAR(64) NOT NULL,
 response_status INTEGER,
 response_body TEXT,
 created_at TIMESTAMPTZ NOT NULL,
 expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_idempotency_expires_at ON idempotency_records(expires_at);
