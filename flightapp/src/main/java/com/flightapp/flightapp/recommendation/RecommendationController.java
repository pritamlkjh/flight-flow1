package com.flightapp.flightapp.recommendation;

import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RecommendationController {
    private final RecommendationService recommendationService;

    @GetMapping("/recommendations/home")
    public RecommendationDtos.HomeRecommendationsDto home(@AuthenticationPrincipal UserPrincipal principal) {
        return recommendationService.getHomeRecommendations(principal != null ? principal.id() : null);
    }

    @GetMapping("/recommendations/alternatives/{dealId}")
    public List<RecommendationDtos.RecommendedDealDto> alternatives(@PathVariable Long dealId) {
        return recommendationService.getAlternatives(dealId);
    }

    @PostMapping("/interactions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void trackInteraction(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody RecommendationDtos.InteractionRequest req
    ) {
        recommendationService.recordInteraction(principal != null ? principal.id() : null, req);
    }
}
