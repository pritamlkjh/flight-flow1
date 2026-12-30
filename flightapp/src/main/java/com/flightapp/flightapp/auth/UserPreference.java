package com.flightapp.flightapp.auth;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "user_preferences")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserPreference {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "home_airport_code", nullable = false, length = 3)
    @Builder.Default
    private String homeAirportCode = "CCU";

    @Column(name = "min_budget", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal minBudget = new BigDecimal("2000.00");

    @Column(name = "max_budget", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal maxBudget = new BigDecimal("10000.00");

    @Column(name = "preferred_vibes", nullable = false)
    @Builder.Default
    private String preferredVibes = "beaches,food";

    @Column(name = "preferred_cabin", nullable = false, length = 30)
    @Builder.Default
    private String preferredCabin = "ECONOMY";

    @Column(name = "direct_only", nullable = false)
    @Builder.Default
    private boolean directOnly = false;

    @Column(name = "onboarding_completed", nullable = false)
    @Builder.Default
    private boolean onboardingCompleted = false;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
