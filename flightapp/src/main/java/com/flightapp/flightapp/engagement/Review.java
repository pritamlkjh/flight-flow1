package com.flightapp.flightapp.engagement;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "reviews")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "deal_id", nullable = false)
    private Long dealId;

    @Column(name = "route_key", nullable = false, length = 10)
    private String routeKey;

    @Column(nullable = false)
    private int punctuality;

    @Column(nullable = false)
    private int comfort;

    @Column(nullable = false)
    private int crew;

    @Column(name = "value_score", nullable = false)
    private int valueScore;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
