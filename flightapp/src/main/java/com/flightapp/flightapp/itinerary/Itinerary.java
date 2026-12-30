package com.flightapp.flightapp.itinerary;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "itineraries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Itinerary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "booking_id")
    private Long bookingId;

    @Column(name = "deal_id")
    private Long dealId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "destination_code", nullable = false, length = 3)
    private String destinationCode;

    @Column(name = "destination_city", nullable = false, length = 100)
    private String destinationCity;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "travelers_count", nullable = false)
    @Builder.Default
    private int travelersCount = 1;

    @Column(name = "target_budget", nullable = false, precision = 12, scale = 2)
    private BigDecimal targetBudget;

    @Column(name = "flight_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal flightCost = BigDecimal.ZERO;

    @Column(name = "estimated_stay_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal estimatedStayCost = BigDecimal.ZERO;

    @Column(name = "estimated_food_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal estimatedFoodCost = BigDecimal.ZERO;

    @Column(name = "estimated_transit_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal estimatedTransitCost = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String pace = "BALANCED";

    @Column(name = "travel_group", nullable = false, length = 20)
    @Builder.Default
    private String travelGroup = "FRIENDS";

    @Column(nullable = false)
    @Builder.Default
    private String interests = "";

    @Column(name = "packing_checklist", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String packingChecklist = "";

    @Column(name = "transit_tips", nullable = false, columnDefinition = "TEXT")
    @Builder.Default
    private String transitTips = "";

    @Column(name = "share_token", nullable = false, unique = true, length = 64)
    private String shareToken;

    @Column(name = "is_public", nullable = false)
    @Builder.Default
    private boolean isPublic = false;

    @Column(name = "generation_source", nullable = false, length = 30)
    @Builder.Default
    private String generationSource = "CURATED";

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "itinerary", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("dayNumber ASC")
    @Builder.Default
    private List<ItineraryDay> days = new ArrayList<>();
}
