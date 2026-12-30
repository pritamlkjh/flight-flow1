CREATE TABLE destinations (
    id BIGSERIAL PRIMARY KEY,
    airport_code VARCHAR(3) NOT NULL UNIQUE REFERENCES airports(code),
    name VARCHAR(120) NOT NULL,
    region VARCHAR(80) NOT NULL,
    vibe_tags VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    avg_daily_budget NUMERIC(12, 2) NOT NULL DEFAULT 2500.00,
    best_months VARCHAR(80) NOT NULL,
    transit_tips TEXT NOT NULL,
    packing_tips TEXT NOT NULL,
    highlights_json TEXT NOT NULL,
    embedding vector(768)
);

CREATE TABLE flight_deals (
    id BIGSERIAL PRIMARY KEY,
    flight_number VARCHAR(20) NOT NULL,
    airline_code VARCHAR(10) NOT NULL REFERENCES airlines(code),
    departure_code VARCHAR(3) NOT NULL REFERENCES airports(code),
    arrival_code VARCHAR(3) NOT NULL REFERENCES airports(code),
    departure_city VARCHAR(100) NOT NULL,
    arrival_city VARCHAR(100) NOT NULL,
    departure_time TIMESTAMPTZ NOT NULL,
    arrival_time TIMESTAMPTZ NOT NULL,
    duration_minutes INT NOT NULL,
    stops INT NOT NULL DEFAULT 0,
    layover_airport VARCHAR(3),
    aircraft_type VARCHAR(60) NOT NULL DEFAULT 'Airbus A320neo',
    cabin_class VARCHAR(30) NOT NULL DEFAULT 'ECONOMY',
    cabin_bag_kg INT NOT NULL DEFAULT 7,
    checkin_bag_kg INT NOT NULL DEFAULT 15,
    original_price NUMERIC(12, 2) NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    student_discount_pct INT NOT NULL DEFAULT 5,
    senior_discount_pct INT NOT NULL DEFAULT 8,
    armed_forces_discount_pct INT NOT NULL DEFAULT 10,
    total_seats INT NOT NULL DEFAULT 30,
    available_seats INT NOT NULL DEFAULT 30,
    status VARCHAR(25) NOT NULL DEFAULT 'LIVE',
    dynamic_pricing_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    min_dynamic_price NUMERIC(12, 2),
    max_dynamic_price NUMERIC(12, 2),
    publish_at TIMESTAMPTZ,
    expiry_time TIMESTAMPTZ NOT NULL,
    cancellation_policy_code VARCHAR(40) NOT NULL DEFAULT 'FLEX_STD',
    ai_summary VARCHAR(400),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_flight_deals_route_status ON flight_deals (departure_code, arrival_code, status, deleted);
CREATE INDEX idx_flight_deals_expiry ON flight_deals (expiry_time);

CREATE TABLE deal_price_history (
    id BIGSERIAL PRIMARY KEY,
    deal_id BIGINT REFERENCES flight_deals(id) ON DELETE SET NULL,
    route_key VARCHAR(10) NOT NULL,
    price NUMERIC(12, 2) NOT NULL,
    reason VARCHAR(120) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_price_history_route ON deal_price_history (route_key, recorded_at DESC);

CREATE TABLE seats (
    id BIGSERIAL PRIMARY KEY,
    deal_id BIGINT NOT NULL REFERENCES flight_deals(id) ON DELETE CASCADE,
    seat_code VARCHAR(6) NOT NULL,
    row_num INT NOT NULL,
    col_letter VARCHAR(2) NOT NULL,
    seat_type VARCHAR(20) NOT NULL,
    extra_fee NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    is_exit_row BOOLEAN NOT NULL DEFAULT FALSE,
    is_over_wing BOOLEAN NOT NULL DEFAULT FALSE,
    has_power_outlet BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    held_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    held_until TIMESTAMPTZ,
    UNIQUE (deal_id, seat_code)
);

CREATE INDEX idx_seats_deal_status ON seats (deal_id, status);
