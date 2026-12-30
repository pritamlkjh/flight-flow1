package com.flightapp.flightapp.admin;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "feature_flags")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FeatureFlag {
    @Id
    @Column(name = "flag_key", length = 60)
    private String flagKey;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false)
    private String description;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
