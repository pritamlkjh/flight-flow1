package com.flightapp.flightapp.itinerary;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ItineraryDtos {
    public record GenerateRequest(
        Long bookingId,
        Long dealId,
        String destinationCode,
        @Min(1) @Max(10) int durationDays,
        @Min(1) @Max(12) int travelersCount,
        @NotNull @DecimalMin("2000") BigDecimal targetBudget,
        String pace,
        String travelGroup,
        List<String> interests,
        LocalDate startDate
    ) {}

    public record ItemInput(
        Long id,
        @NotBlank @Size(max = 160) String title,
        String category,
        @NotBlank String startTime,
        @NotBlank String endTime,
        String locationName,
        Double latitude,
        Double longitude,
        @DecimalMin("0") BigDecimal estimatedCost,
        String notes,
        int sortOrder
    ) {}

    public record DayInput(
        Long id,
        int dayNumber,
        LocalDate dayDate,
        @NotBlank String theme,
        @Valid List<ItemInput> items
    ) {}

    public record UpdateItineraryRequest(
        @NotBlank @Size(max = 180) String title,
        @DecimalMin("1000") BigDecimal targetBudget,
        boolean isPublic,
        String packingChecklist,
        @Valid List<DayInput> days
    ) {}

    public record ReorderItemRef(Long itemId, Long targetDayId, int sortOrder) {}

    public record ReorderRequest(@NotEmpty List<ReorderItemRef> moves) {}

    public record VoteRequest(@NotNull Long itemId) {}
}
