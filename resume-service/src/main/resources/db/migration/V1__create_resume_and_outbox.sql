CREATE TABLE resume_documents (
 id UUID PRIMARY KEY,
 owner_id VARCHAR(160) NOT NULL,
 original_filename VARCHAR(255) NOT NULL,
 content_type VARCHAR(100) NOT NULL,
 size_bytes BIGINT NOT NULL CHECK (size_bytes > 0),
 sha256 CHAR(64) NOT NULL,
 storage_key VARCHAR(500) NOT NULL UNIQUE,
 created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_resume_owner_created ON resume_documents(owner_id, created_at DESC);
CREATE TABLE outbox_events (
 id UUID PRIMARY KEY,
 topic VARCHAR(200) NOT NULL,
 aggregate_id VARCHAR(160) NOT NULL,
 payload TEXT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL,
 published_at TIMESTAMPTZ NULL,
 attempts INTEGER NOT NULL DEFAULT 0,
 last_error VARCHAR(1000) NULL
);
CREATE INDEX idx_outbox_pending ON outbox_events(published_at, created_at);