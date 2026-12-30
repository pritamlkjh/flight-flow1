package com.flightapp.flightapp.recommendation;

import com.flightapp.flightapp.deal.DealDtos;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public final class RecommendationDtos {
    public record RecommendedDealDto(
        DealDtos.DealDto deal,
        int matchScore,
        List<String> whyRecommended
    ) {}

    public record HomeRecommendationsDto(
        String homeAirport,
        boolean personalized,
        List<RecommendedDealDto> pickedForYou,
        List<RecommendedDealDto> weekendEscapes,
        List<RecommendedDealDto> under5000,
        List<RecommendedDealDto> trendingNow
    ) {}

    public record InteractionRequest(
        Long dealId,
        @NotBlank String arrivalCode,
        @NotBlank String interactionType
    ) {}
}
