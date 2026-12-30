CREATE TABLE user_interactions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    deal_id BIGINT REFERENCES flight_deals(id) ON DELETE CASCADE,
    arrival_code VARCHAR(3) NOT NULL,
    interaction_type VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_interactions_user ON user_interactions (user_id, created_at DESC);
CREATE INDEX idx_interactions_arrival ON user_interactions (arrival_code, interaction_type);

CREATE TABLE watchlist_items (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    deal_id BIGINT NOT NULL REFERENCES flight_deals(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, deal_id)
);

CREATE TABLE price_alerts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    departure_code VARCHAR(3) NOT NULL,
    arrival_code VARCHAR(3) NOT NULL,
    target_price NUMERIC(12, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    triggered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(140) NOT NULL,
    message TEXT NOT NULL,
    category VARCHAR(30) NOT NULL DEFAULT 'INFO',
    link_url VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE reviews (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    deal_id BIGINT NOT NULL REFERENCES flight_deals(id) ON DELETE CASCADE,
    route_key VARCHAR(10) NOT NULL,
    punctuality INT NOT NULL CHECK (punctuality BETWEEN 1 AND 5),
    comfort INT NOT NULL CHECK (comfort BETWEEN 1 AND 5),
    crew INT NOT NULL CHECK (crew BETWEEN 1 AND 5),
    value_score INT NOT NULL CHECK (value_score BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reviews_route ON reviews (route_key, created_at DESC);
