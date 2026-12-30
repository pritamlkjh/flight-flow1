package com.flightapp.flightapp.deal;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "flight_deals")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FlightDeal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flight_number", nullable = false, length = 20)
    private String flightNumber;

    @Column(name = "airline_code", nullable = false, length = 10)
    private String airlineCode;

    @Column(name = "departure_code", nullable = false, length = 3)
    private String departureCode;

    @Column(name = "arrival_code", nullable = false, length = 3)
    private String arrivalCode;

    @Column(name = "departure_city", nullable = false, length = 100)
    private String departureCity;

    @Column(name = "arrival_city", nullable = false, length = 100)
    private String arrivalCity;

    @Column(name = "departure_time", nullable = false)
    private Instant departureTime;

    @Column(name = "arrival_time", nullable = false)
    private Instant arrivalTime;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(nullable = false)
    @Builder.Default
    private int stops = 0;

    @Column(name = "layover_airport", length = 3)
    private String layoverAirport;

    @Column(name = "aircraft_type", nullable = false, length = 60)
    @Builder.Default
    private String aircraftType = "Airbus A320neo";

    @Column(name = "cabin_class", nullable = false, length = 30)
    @Builder.Default
    private String cabinClass = "ECONOMY";

    @Column(name = "cabin_bag_kg", nullable = false)
    @Builder.Default
    private int cabinBagKg = 7;

    @Column(name = "checkin_bag_kg", nullable = false)
    @Builder.Default
    private int checkinBagKg = 15;

    @Column(name = "original_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal originalPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "student_discount_pct", nullable = false)
    @Builder.Default
    private int studentDiscountPct = 5;

    @Column(name = "senior_discount_pct", nullable = false)
    @Builder.Default
    private int seniorDiscountPct = 8;

    @Column(name = "armed_forces_discount_pct", nullable = false)
    @Builder.Default
    private int armedForcesDiscountPct = 10;

    @Column(name = "total_seats", nullable = false)
    @Builder.Default
    private int totalSeats = 30;

    @Column(name = "available_seats", nullable = false)
    @Builder.Default
    private int availableSeats = 30;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    @Builder.Default
    private DealStatus status = DealStatus.LIVE;

    @Column(name = "dynamic_pricing_enabled", nullable = false)
    @Builder.Default
    private boolean dynamicPricingEnabled = false;

    @Column(name = "min_dynamic_price", precision = 12, scale = 2)
    private BigDecimal minDynamicPrice;

    @Column(name = "max_dynamic_price", precision = 12, scale = 2)
    private BigDecimal maxDynamicPrice;

    @Column(name = "publish_at")
    private Instant publishAt;

    @Column(name = "expiry_time", nullable = false)
    private Instant expiryTime;

    @Column(name = "cancellation_policy_code", nullable = false, length = 40)
    @Builder.Default
    private String cancellationPolicyCode = "FLEX_STD";

    @Column(name = "ai_summary", length = 400)
    private String aiSummary;

    @Column(nullable = false)
    @Builder.Default
    private boolean deleted = false;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    public String routeKey() {
        return departureCode + "-" + arrivalCode;
    }
}
