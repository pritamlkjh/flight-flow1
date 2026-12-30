package com.flightapp.flightapp.deal;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DealDtos {
    public record DealDto(
        Long id,
        String flightNumber,
        String airlineCode,
        String airlineName,
        String airlineColor,
        String departureCode,
        String arrivalCode,
        String departureCity,
        String arrivalCity,
        Instant departureTime,
        Instant arrivalTime,
        int durationMinutes,
        int stops,
        String layoverAirport,
        String aircraftType,
        String cabinClass,
        int cabinBagKg,
        int checkinBagKg,
        BigDecimal originalPrice,
        BigDecimal price,
        int discountPct,
        int studentDiscountPct,
        int seniorDiscountPct,
        int armedForcesDiscountPct,
        int totalSeats,
        int availableSeats,
        DealStatus status,
        boolean dynamicPricingEnabled,
        BigDecimal minDynamicPrice,
        BigDecimal maxDynamicPrice,
        Instant expiryTime,
        String cancellationPolicyCode,
        String aiSummary,
        String dealQualityLabel,
        int dealQualityScore,
        String buyAdvice,
        String buyAdviceReason,
        List<String> vibeTags,
        double arrivalLat,
        double arrivalLng,
        double departureLat,
        double departureLng
    ) {}

    public record DealRequest(
        @NotBlank @Size(max = 20) String flightNumber,
        @NotBlank @Size(max = 10) String airlineCode,
        @NotBlank @Size(min = 3, max = 3) String departureCode,
        @NotBlank @Size(min = 3, max = 3) String arrivalCode,
        @NotNull Instant departureTime,
        @NotNull Instant arrivalTime,
        @Min(0) @Max(3) int stops,
        String layoverAirport,
        @Size(max = 60) String aircraftType,
        @NotBlank String cabinClass,
        @Min(5) @Max(15) int cabinBagKg,
        @Min(0) @Max(40) int checkinBagKg,
        @NotNull @DecimalMin("100") BigDecimal originalPrice,
        @NotNull @DecimalMin("100") BigDecimal price,
        @Min(1) @Max(300) int totalSeats,
        @NotNull @Future Instant expiryTime,
        String cancellationPolicyCode,
        boolean dynamicPricingEnabled,
        BigDecimal minDynamicPrice,
        BigDecimal maxDynamicPrice,
        Instant publishAt,
        DealStatus status,
        boolean confirmAnomaly
    ) {}

    public record DealStatusRequest(@NotNull DealStatus status) {}

    public record PricePointDto(Instant recordedAt, BigDecimal price, String reason) {}

    public record PriceAnalysisDto(
        Long dealId,
        String routeKey,
        BigDecimal currentPrice,
        BigDecimal routeMedian,
        BigDecimal routeMin,
        BigDecimal routeMax,
        String qualityLabel,
        int qualityScore,
        String buyAdvice,
        String buyAdviceReason,
        List<PricePointDto> history
    ) {}

    public record ConnectingRouteDto(
        DealDto leg1,
        DealDto leg2,
        int layoverMinutes,
        int totalDurationMinutes,
        BigDecimal totalPrice,
        boolean selfTransfer,
        String warning
    ) {}

    public record HeatmapCellDto(LocalDate date, BigDecimal minPrice, long dealCount) {}

    public record ExploreDestinationDto(
        String airportCode,
        String city,
        String name,
        String region,
        double latitude,
        double longitude,
        double departureLat,
        double departureLng,
        BigDecimal minPrice,
        long dealCount,
        Long cheapestDealId,
        List<String> vibeTags,
        String bestMonths,
        BigDecimal avgDailyBudget,
        String description
    ) {}

    public record NlSearchRequest(@NotBlank @Size(max = 300) String query) {}

    public record NlSearchResponse(
        String parsedSummary,
        String from,
        String to,
        BigDecimal maxPrice,
        Integer maxStops,
        String sortBy,
        String source,
        List<DealDto> deals
    ) {}
}
