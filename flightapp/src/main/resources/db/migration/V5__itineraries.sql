CREATE TABLE itineraries (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    booking_id BIGINT REFERENCES bookings(id) ON DELETE SET NULL,
    deal_id BIGINT REFERENCES flight_deals(id) ON DELETE SET NULL,
    title VARCHAR(180) NOT NULL,
    destination_code VARCHAR(3) NOT NULL,
    destination_city VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    travelers_count INT NOT NULL DEFAULT 1,
    target_budget NUMERIC(12, 2) NOT NULL DEFAULT 15000.00,
    flight_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    estimated_stay_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    estimated_food_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    estimated_transit_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    pace VARCHAR(20) NOT NULL DEFAULT 'BALANCED',
    travel_group VARCHAR(20) NOT NULL DEFAULT 'FRIENDS',
    interests VARCHAR(255) NOT NULL DEFAULT '',
    packing_checklist TEXT NOT NULL DEFAULT '',
    transit_tips TEXT NOT NULL DEFAULT '',
    share_token VARCHAR(64) NOT NULL UNIQUE,
    is_public BOOLEAN NOT NULL DEFAULT FALSE,
    generation_source VARCHAR(30) NOT NULL DEFAULT 'CURATED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE itinerary_days (
    id BIGSERIAL PRIMARY KEY,
    itinerary_id BIGINT NOT NULL REFERENCES itineraries(id) ON DELETE CASCADE,
    day_number INT NOT NULL,
    day_date DATE NOT NULL,
    theme VARCHAR(140) NOT NULL
);

CREATE TABLE itinerary_items (
    id BIGSERIAL PRIMARY KEY,
    day_id BIGINT NOT NULL REFERENCES itinerary_days(id) ON DELETE CASCADE,
    title VARCHAR(160) NOT NULL,
    category VARCHAR(40) NOT NULL DEFAULT 'SIGHTSEEING',
    start_time VARCHAR(10) NOT NULL,
    end_time VARCHAR(10) NOT NULL,
    location_name VARCHAR(160),
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    estimated_cost NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    notes TEXT,
    sort_order INT NOT NULL DEFAULT 0,
    upvotes INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_itinerary_user ON itineraries (user_id, created_at DESC);
