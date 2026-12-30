package com.flightapp.flightapp.seat;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "seats")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Seat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "deal_id", nullable = false)
    private Long dealId;

    @Column(name = "seat_code", nullable = false, length = 6)
    private String seatCode;

    @Column(name = "row_num", nullable = false)
    private int rowNum;

    @Column(name = "col_letter", nullable = false, length = 2)
    private String colLetter;

    @Column(name = "seat_type", nullable = false, length = 20)
    private String seatType;

    @Column(name = "extra_fee", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal extraFee = BigDecimal.ZERO;

    @Column(name = "is_exit_row", nullable = false)
    @Builder.Default
    private boolean exitRow = false;

    @Column(name = "is_over_wing", nullable = false)
    @Builder.Default
    private boolean overWing = false;

    @Column(name = "has_power_outlet", nullable = false)
    @Builder.Default
    private boolean powerOutlet = false;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "AVAILABLE";

    @Column(name = "held_by_user_id")
    private Long heldByUserId;

    @Column(name = "held_until")
    private Instant heldUntil;
}
