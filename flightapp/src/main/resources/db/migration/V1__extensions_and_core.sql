CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    phone VARCHAR(25),
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'USER',
    wallet_balance NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    loyalty_points INT NOT NULL DEFAULT 0,
    demo_account BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE user_preferences (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    home_airport_code VARCHAR(3) NOT NULL DEFAULT 'CCU',
    min_budget NUMERIC(12, 2) NOT NULL DEFAULT 2000.00,
    max_budget NUMERIC(12, 2) NOT NULL DEFAULT 10000.00,
    preferred_vibes TEXT NOT NULL DEFAULT 'beaches,food',
    preferred_cabin VARCHAR(30) NOT NULL DEFAULT 'ECONOMY',
    direct_only BOOLEAN NOT NULL DEFAULT FALSE,
    onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE saved_travelers (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    full_name VARCHAR(120) NOT NULL,
    passenger_type VARCHAR(15) NOT NULL DEFAULT 'ADULT',
    age INT NOT NULL DEFAULT 25,
    meal_preference VARCHAR(30) NOT NULL DEFAULT 'NONE',
    special_assistance VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE airlines (
    code VARCHAR(10) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    accent_color VARCHAR(20) NOT NULL DEFAULT '#2f7df6',
    cabin_bag_kg INT NOT NULL DEFAULT 7,
    checkin_bag_kg INT NOT NULL DEFAULT 15
);

CREATE TABLE airports (
    code VARCHAR(3) PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100),
    country VARCHAR(80) NOT NULL DEFAULT 'India',
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    aliases VARCHAR(255) NOT NULL DEFAULT '',
    is_international BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_airports_search_trgm ON airports
    USING GIN ((lower(code || ' ' || city || ' ' || name || ' ' || aliases)) gin_trgm_ops);
