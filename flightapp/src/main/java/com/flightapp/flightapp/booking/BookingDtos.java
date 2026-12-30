package com.flightapp.flightapp.booking;

import com.flightapp.flightapp.deal.DealDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class BookingDtos {
    public record PassengerInput(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank String passengerType,
        @Min(0) @Max(110) int age,
        String seatCode,
        String mealPreference,
        String specialAssistance
    ) {}

    public record BookingRequest(
        @NotNull Long dealId,
        @NotBlank @Email String contactEmail,
        @NotBlank @Pattern(regexp = "^[+]?[0-9\\s-]{10,16}$", message = "Enter a valid phone number") String contactPhone,
        String specialFareType,
        @NotEmpty @Valid List<PassengerInput> passengers,
        int extraBaggageKg,
        boolean priorityBoarding,
        boolean delayInsurance,
        String promoCode,
        String cardBin,
        boolean useWallet,
        String gstCompanyName,
        String gstNumber,
        BigDecimal expectedUnitPrice,
        String paymentOutcome
    ) {}

    public record VerifyFareRequest(
        @NotNull Long dealId,
        @NotNull BigDecimal expectedUnitPrice,
        int seatCount
    ) {}

    public record VerifyFareResponse(
        boolean changed,
        BigDecimal currentUnitPrice,
        int availableSeats,
        String message
    ) {}

    public record CancelRequest(String refundMode) {}

    public record RefundSlabDto(String label, int refundPct, BigDecimal estimatedAmount) {}

    public record BookingDto(
        Long id,
        String pnr,
        Long dealId,
        String contactEmail,
        String contactPhone,
        String specialFareType,
        String status,
        BigDecimal baseFare,
        BigDecimal taxesAndFees,
        BigDecimal addonsTotal,
        BigDecimal seatFeesTotal,
        BigDecimal discountAmount,
        BigDecimal walletUsed,
        BigDecimal totalAmount,
        BigDecimal payableAmount,
        String promoCode,
        int extraBaggageKg,
        boolean priorityBoarding,
        boolean delayInsurance,
        boolean delayClaimPaid,
        String flightStatus,
        String gstCompanyName,
        String gstNumber,
        BigDecimal refundAmount,
        String refundMode,
        Instant bookedAt,
        Instant cancelledAt,
        List<Passenger> passengers,
        DealDtos.DealDto deal,
        List<RefundSlabDto> refundTimeline
    ) {}

    public record WalletSummaryDto(
        BigDecimal balance,
        int loyaltyPoints,
        String loyaltyTier,
        List<WalletTransaction> transactions
    ) {}
}
