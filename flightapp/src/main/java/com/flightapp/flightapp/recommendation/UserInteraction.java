package com.flightapp.flightapp.recommendation;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "user_interactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UserInteraction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "deal_id")
    private Long dealId;

    @Column(name = "arrival_code", nullable = false, length = 3)
    private String arrivalCode;

    @Column(name = "interaction_type", nullable = false, length = 20)
    private String interactionType;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
