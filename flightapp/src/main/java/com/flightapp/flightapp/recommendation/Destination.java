package com.flightapp.flightapp.recommendation;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "destinations")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Destination {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "airport_code", nullable = false, unique = true, length = 3)
    private String airportCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String region;

    @Column(name = "vibe_tags", nullable = false)
    private String vibeTags;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "avg_daily_budget", nullable = false, precision = 12, scale = 2)
    private BigDecimal avgDailyBudget;

    @Column(name = "best_months", nullable = false, length = 80)
    private String bestMonths;

    @Column(name = "transit_tips", nullable = false, columnDefinition = "TEXT")
    private String transitTips;

    @Column(name = "packing_tips", nullable = false, columnDefinition = "TEXT")
    private String packingTips;

    @Column(name = "highlights_json", nullable = false, columnDefinition = "TEXT")
    private String highlightsJson;
}
