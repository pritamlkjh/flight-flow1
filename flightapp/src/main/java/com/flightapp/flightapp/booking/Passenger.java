package com.flightapp.flightapp.booking;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "passengers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Passenger {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    @JsonIgnore
    private Booking booking;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "passenger_type", nullable = false, length = 15)
    @Builder.Default
    private String passengerType = "ADULT";

    @Column(nullable = false)
    private int age;

    @Column(name = "seat_code", length = 6)
    private String seatCode;

    @Column(name = "meal_preference", nullable = false, length = 30)
    @Builder.Default
    private String mealPreference = "NONE";

    @Column(name = "special_assistance", length = 100)
    private String specialAssistance;
}
