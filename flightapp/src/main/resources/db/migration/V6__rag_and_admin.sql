CREATE TABLE policy_chunks (
    id BIGSERIAL PRIMARY KEY,
    source_doc VARCHAR(120) NOT NULL,
    section_ref VARCHAR(60) NOT NULL,
    title VARCHAR(160) NOT NULL,
    content TEXT NOT NULL,
    embedding vector(768)
);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    actor_email VARCHAR(180) NOT NULL,
    action VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id VARCHAR(60) NOT NULL,
    before_json TEXT,
    after_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);

CREATE TABLE feature_flags (
    flag_key VARCHAR(60) PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    description VARCHAR(255) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE ai_cache (
    cache_key VARCHAR(128) PRIMARY KEY,
    response_text TEXT NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE support_tickets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    pnr VARCHAR(12),
    subject VARCHAR(160) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'OPEN',
    admin_note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
