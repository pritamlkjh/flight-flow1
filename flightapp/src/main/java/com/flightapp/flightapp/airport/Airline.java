package com.flightapp.flightapp.airport;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "airlines")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Airline {
    @Id
    @Column(length = 10)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "accent_color", nullable = false, length = 20)
    private String accentColor;

    @Column(name = "cabin_bag_kg", nullable = false)
    private int cabinBagKg;

    @Column(name = "checkin_bag_kg", nullable = false)
    private int checkinBagKg;
}
