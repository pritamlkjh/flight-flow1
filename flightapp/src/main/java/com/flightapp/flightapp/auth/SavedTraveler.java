package com.flightapp.flightapp.auth;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "saved_travelers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SavedTraveler {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "passenger_type", nullable = false, length = 15)
    @Builder.Default
    private String passengerType = "ADULT";

    @Column(nullable = false)
    @Builder.Default
    private int age = 25;

    @Column(name = "meal_preference", nullable = false, length = 30)
    @Builder.Default
    private String mealPreference = "NONE";

    @Column(name = "special_assistance", length = 100)
    private String specialAssistance;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
