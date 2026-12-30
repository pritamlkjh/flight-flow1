package com.flightapp.flightapp.booking;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String pnr;

    @Column(name = "idempotency_key", unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "deal_id", nullable = false)
    private Long dealId;

    @Column(name = "contact_email", nullable = false, length = 180)
    private String contactEmail;

    @Column(name = "contact_phone", nullable = false, length = 25)
    private String contactPhone;

    @Column(name = "special_fare_type", nullable = false, length = 30)
    @Builder.Default
    private String specialFareType = "REGULAR";

    @Column(nullable = false, length = 25)
    private String status;

    @Column(name = "base_fare", nullable = false, precision = 12, scale = 2)
    private BigDecimal baseFare;

    @Column(name = "taxes_and_fees", nullable = false, precision = 12, scale = 2)
    private BigDecimal taxesAndFees;

    @Column(name = "addons_total", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal addonsTotal = BigDecimal.ZERO;

    @Column(name = "seat_fees_total", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal seatFeesTotal = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "wallet_used", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal walletUsed = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "payable_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal payableAmount;

    @Column(name = "promo_code", length = 40)
    private String promoCode;

    @Column(name = "extra_baggage_kg", nullable = false)
    @Builder.Default
    private int extraBaggageKg = 0;

    @Column(name = "priority_boarding", nullable = false)
    @Builder.Default
    private boolean priorityBoarding = false;

    @Column(name = "delay_insurance", nullable = false)
    @Builder.Default
    private boolean delayInsurance = false;

    @Column(name = "delay_claim_paid", nullable = false)
    @Builder.Default
    private boolean delayClaimPaid = false;

    @Column(name = "flight_status", nullable = false, length = 30)
    @Builder.Default
    private String flightStatus = "ON_TIME";

    @Column(name = "gst_company_name", length = 160)
    private String gstCompanyName;

    @Column(name = "gst_number", length = 30)
    private String gstNumber;

    @Column(name = "refund_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(name = "refund_mode", length = 30)
    private String refundMode;

    @Column(name = "hold_expires_at")
    private Instant holdExpiresAt;

    @Column(name = "booked_at", nullable = false)
    @Builder.Default
    private Instant bookedAt = Instant.now();

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<Passenger> passengers = new ArrayList<>();
}
