-- Non-destructive migration for existing FlightFlow v1 databases (public.special_deal / public.booking).
-- On fresh v2 databases this migration is a safe no-op. Existing v1 tables are preserved intact as backup.

DO $$
DECLARE
    sd RECORD;
    dep_code VARCHAR(3);
    arr_code VARCHAR(3);
    dep_city_clean VARCHAR(100);
    arr_city_clean VARCHAR(100);
    exp_ts TIMESTAMPTZ;
    migrated_deals INT := 0;
    skipped_deals INT := 0;
    legacy_bookings INT := 0;
BEGIN
    IF to_regclass('public.special_deal') IS NOT NULL THEN
        FOR sd IN
            SELECT id, departure_city, arrival_city, price, expiry_time
            FROM public.special_deal
            ORDER BY id
        LOOP
            SELECT code, city INTO dep_code, dep_city_clean
            FROM airports
            WHERE lower(code) = lower(trim(coalesce(sd.departure_city, '')))
               OR lower(city) = lower(trim(coalesce(sd.departure_city, '')))
               OR lower(aliases) LIKE '%' || lower(trim(coalesce(sd.departure_city, '___'))) || '%'
            ORDER BY CASE WHEN lower(city) = lower(trim(coalesce(sd.departure_city, ''))) THEN 0 ELSE 1 END
            LIMIT 1;

            SELECT code, city INTO arr_code, arr_city_clean
            FROM airports
            WHERE lower(code) = lower(trim(coalesce(sd.arrival_city, '')))
               OR lower(city) = lower(trim(coalesce(sd.arrival_city, '')))
               OR lower(aliases) LIKE '%' || lower(trim(coalesce(sd.arrival_city, '___'))) || '%'
            ORDER BY CASE WHEN lower(city) = lower(trim(coalesce(sd.arrival_city, ''))) THEN 0 ELSE 1 END
            LIMIT 1;

            IF dep_code IS NOT NULL AND arr_code IS NOT NULL AND dep_code <> arr_code AND coalesce(sd.price, 0) > 0 THEN
                exp_ts := coalesce(sd.expiry_time AT TIME ZONE 'UTC', NOW() - INTERVAL '1 day');
                IF NOT EXISTS (SELECT 1 FROM flight_deals WHERE flight_number = 'FF-LEG-' || sd.id) THEN
                    INSERT INTO flight_deals (
                        flight_number, airline_code, departure_code, arrival_code,
                        departure_city, arrival_city, departure_time, arrival_time,
                        duration_minutes, stops, aircraft_type, cabin_class,
                        cabin_bag_kg, checkin_bag_kg, original_price, price,
                        total_seats, available_seats, status, expiry_time,
                        cancellation_policy_code, ai_summary
                    ) VALUES (
                        'FF-LEG-' || sd.id, '6E', dep_code, arr_code,
                        dep_city_clean, arr_city_clean,
                        GREATEST(exp_ts, NOW()) + INTERVAL '2 days',
                        GREATEST(exp_ts, NOW()) + INTERVAL '2 days 2 hours 15 minutes',
                        135, 0, 'Airbus A320neo', 'ECONOMY',
                        7, 15,
                        ROUND((sd.price::numeric * 1.25), 2),
                        ROUND(sd.price::numeric, 2),
                        30, 20,
                        CASE WHEN exp_ts > NOW() THEN 'LIVE' ELSE 'EXPIRED' END,
                        exp_ts,
                        'FLEX_STD',
                        'Migrated from FlightFlow v1 special_deal #' || sd.id
                    );
                    migrated_deals := migrated_deals + 1;
                END IF;
            ELSE
                skipped_deals := skipped_deals + 1;
            END IF;
        END LOOP;

        IF to_regclass('public.booking') IS NOT NULL THEN
            SELECT count(*) INTO legacy_bookings FROM public.booking;
        END IF;

        INSERT INTO audit_logs (actor_email, action, entity_type, entity_id, before_json, after_json)
        VALUES (
            'flyway@flightflow.in',
            'LEGACY_V1_MIGRATION',
            'Database',
            'v1->v2',
            'special_deal/booking preserved',
            'migrated_deals=' || migrated_deals || ', skipped_deals=' || skipped_deals || ', legacy_bookings_preserved=' || legacy_bookings
        );
    END IF;
END $$;
