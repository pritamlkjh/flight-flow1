CREATE TABLE promo_codes (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value NUMERIC(12, 2) NOT NULL,
    max_discount NUMERIC(12, 2),
    min_order_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    bank_bin_prefix VARCHAR(10),
    max_uses INT NOT NULL DEFAULT 100,
    used_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    pnr VARCHAR(12) NOT NULL UNIQUE,
    idempotency_key VARCHAR(100) UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    deal_id BIGINT NOT NULL REFERENCES flight_deals(id),
    contact_email VARCHAR(180) NOT NULL,
    contact_phone VARCHAR(25) NOT NULL,
    special_fare_type VARCHAR(30) NOT NULL DEFAULT 'REGULAR',
    status VARCHAR(25) NOT NULL,
    base_fare NUMERIC(12, 2) NOT NULL,
    taxes_and_fees NUMERIC(12, 2) NOT NULL,
    addons_total NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    seat_fees_total NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    wallet_used NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    total_amount NUMERIC(12, 2) NOT NULL,
    payable_amount NUMERIC(12, 2) NOT NULL,
    promo_code VARCHAR(40),
    extra_baggage_kg INT NOT NULL DEFAULT 0,
    priority_boarding BOOLEAN NOT NULL DEFAULT FALSE,
    delay_insurance BOOLEAN NOT NULL DEFAULT FALSE,
    delay_claim_paid BOOLEAN NOT NULL DEFAULT FALSE,
    flight_status VARCHAR(30) NOT NULL DEFAULT 'ON_TIME',
    gst_company_name VARCHAR(160),
    gst_number VARCHAR(30),
    refund_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    refund_mode VARCHAR(30),
    hold_expires_at TIMESTAMPTZ,
    booked_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    cancelled_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_bookings_user ON bookings (user_id, booked_at DESC);
CREATE INDEX idx_bookings_status ON bookings (status);

CREATE TABLE passengers (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    full_name VARCHAR(120) NOT NULL,
    passenger_type VARCHAR(15) NOT NULL DEFAULT 'ADULT',
    age INT NOT NULL,
    seat_code VARCHAR(6),
    meal_preference VARCHAR(30) NOT NULL DEFAULT 'NONE',
    special_assistance VARCHAR(100)
);

CREATE TABLE payments (
    id BIGSERIAL PRIMARY KEY,
    booking_id BIGINT NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    provider VARCHAR(30) NOT NULL,
    provider_order_id VARCHAR(120),
    provider_payment_id VARCHAR(120),
    amount NUMERIC(12, 2) NOT NULL,
    status VARCHAR(25) NOT NULL,
    failure_reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE wallet_transactions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount NUMERIC(12, 2) NOT NULL,
    tx_type VARCHAR(30) NOT NULL,
    reference_code VARCHAR(60),
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
