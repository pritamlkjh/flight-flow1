package com.flightapp.flightapp.recommendation;

import com.flightapp.flightapp.ai.EmbeddingService;
import com.flightapp.flightapp.airport.Airline;
import com.flightapp.flightapp.airport.Airport;
import com.flightapp.flightapp.auth.UserPreference;
import com.flightapp.flightapp.auth.UserPreferenceRepository;
import com.flightapp.flightapp.deal.DealDtos;
import com.flightapp.flightapp.deal.DealService;
import com.flightapp.flightapp.deal.DealStatus;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {
    private final FlightDealRepository dealRepository;
    private final DestinationRepository destinationRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final UserInteractionRepository interactionRepository;
    private final DealService dealService;
    private final EmbeddingService embeddingService;

    public RecommendationDtos.HomeRecommendationsDto getHomeRecommendations(Long userId) {
        UserPreference pref = userId != null
            ? preferenceRepository.findById(userId).orElse(defaultPref())
            : defaultPref();
        String home = pref.getHomeAirportCode() != null ? pref.getHomeAirportCode().toUpperCase() : "CCU";
        Set<String> userVibes = Arrays.stream(pref.getPreferredVibes().toLowerCase().split(","))
            .map(String::trim).filter(s -> !s.isBlank()).collect(Collectors.toSet());

        List<FlightDeal> active = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now())
            .stream().filter(d -> d.getAvailableSeats() > 0).toList();

        // Implicit interaction weights (collaborative + user history)
        Map<String, Long> globalPop = interactionRepository.findTop200ByOrderByCreatedAtDesc().stream()
            .collect(Collectors.groupingBy(UserInteraction::getArrivalCode, Collectors.counting()));
        Set<String> userInterestedArrivals = userId != null
            ? interactionRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(UserInteraction::getArrivalCode).collect(Collectors.toSet())
            : Set.of();

        // pgvector semantic match against user's preferred vibes
        String moodQuery = userVibes.isEmpty() ? "beach heritage food weekend" : String.join(" ", userVibes);
        Map<String, Double> semScores = embeddingService.semanticDestinationScores(moodQuery);

        Map<String, Airline> airlines = dealService.airlineMap();
        Map<String, Airport> airports = dealService.airportMap();
        Map<String, Destination> dests = dealService.destinationMap();
        int currentMonth = Instant.now().atZone(ZoneId.of("Asia/Kolkata")).getMonthValue();

        List<RecommendationDtos.RecommendedDealDto> scored = active.stream()
            .map(d -> scoreDeal(d, pref, userVibes, userInterestedArrivals, globalPop, semScores, currentMonth, airlines, airports, dests))
            .sorted(Comparator.comparingInt(RecommendationDtos.RecommendedDealDto::matchScore).reversed())
            .toList();

        List<RecommendationDtos.RecommendedDealDto> pickedForYou = scored.stream().limit(6).toList();

        List<RecommendationDtos.RecommendedDealDto> weekendEscapes = scored.stream()
            .filter(r -> r.deal().departureCode().equals(home) || isWeekendFriendly(r.deal()))
            .filter(r -> r.deal().durationMinutes() <= 270)
            .limit(6).toList();

        List<RecommendationDtos.RecommendedDealDto> under5000 = scored.stream()
            .filter(r -> r.deal().price().compareTo(new BigDecimal("5000")) <= 0)
            .sorted(Comparator.comparing(r -> r.deal().price()))
            .limit(6).toList();

        List<RecommendationDtos.RecommendedDealDto> trending = scored.stream()
            .sorted(Comparator.comparingLong((RecommendationDtos.RecommendedDealDto r) ->
                globalPop.getOrDefault(r.deal().arrivalCode(), 0L) * 10L + (100 - r.deal().availableSeats())).reversed())
            .limit(6).toList();

        return new RecommendationDtos.HomeRecommendationsDto(home, userId != null && pref.isOnboardingCompleted(),
            pickedForYou, weekendEscapes, under5000, trending);
    }

    public List<RecommendationDtos.RecommendedDealDto> getAlternatives(Long dealId) {
        FlightDeal target = dealRepository.findById(dealId).orElse(null);
        if (target == null) return List.of();
        Destination targetDest = destinationRepository.findByAirportCodeIgnoreCase(target.getArrivalCode()).orElse(null);
        Set<String> targetVibes = targetDest != null
            ? new HashSet<>(dealService.splitTags(targetDest.getVibeTags())) : Set.of();

        Map<String, Airline> airlines = dealService.airlineMap();
        Map<String, Airport> airports = dealService.airportMap();
        Map<String, Destination> dests = dealService.destinationMap();

        return dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now()).stream()
            .filter(d -> !d.getId().equals(dealId) && d.getAvailableSeats() > 0)
            .map(d -> {
                Destination dest = dests.get(d.getArrivalCode());
                List<String> tags = dest != null ? dealService.splitTags(dest.getVibeTags()) : List.of();
                long overlap = tags.stream().filter(targetVibes::contains).count();
                int priceGap = Math.abs(d.getPrice().subtract(target.getPrice()).intValue());
                int score = (int) Math.min(98, 45 + overlap * 16 + Math.max(0, 25 - priceGap / 200));
                List<String> reasons = new ArrayList<>();
                if (overlap > 0) reasons.add("Similar travel vibe");
                if (d.getDepartureCode().equals(target.getDepartureCode())) reasons.add("Same departure airport");
                if (d.getPrice().compareTo(target.getPrice()) <= 0) reasons.add("Lower fare option");
                if (reasons.isEmpty()) reasons.add("Popular alternative");
                return new RecommendationDtos.RecommendedDealDto(dealService.toDto(d, airlines, airports, dests), score, reasons);
            })
            .sorted(Comparator.comparingInt(RecommendationDtos.RecommendedDealDto::matchScore).reversed())
            .limit(4).toList();
    }

    public void recordInteraction(Long userId, RecommendationDtos.InteractionRequest req) {
        interactionRepository.save(UserInteraction.builder()
            .userId(userId)
            .dealId(req.dealId())
            .arrivalCode(req.arrivalCode().trim().toUpperCase())
            .interactionType(req.interactionType().trim().toUpperCase())
            .build());
    }

    private RecommendationDtos.RecommendedDealDto scoreDeal(
        FlightDeal d, UserPreference pref, Set<String> userVibes, Set<String> userArrivals,
        Map<String, Long> globalPop, Map<String, Double> semScores, int month,
        Map<String, Airline> airlines, Map<String, Airport> airports, Map<String, Destination> dests
    ) {
        Destination dest = dests.get(d.getArrivalCode());
        List<String> destVibes = dest != null ? dealService.splitTags(dest.getVibeTags()) : List.of();
        double score = 0;
        List<String> reasons = new ArrayList<>();

        // 1. Content match (vibes + budget + home airport) -> 35 pts
        long vibeMatches = destVibes.stream().filter(userVibes::contains).count();
        if (vibeMatches > 0) {
            score += Math.min(20, vibeMatches * 10);
            reasons.add("Matches " + destVibes.stream().filter(userVibes::contains).findFirst().orElse("") + " vibe");
        }
        if (d.getPrice().compareTo(pref.getMaxBudget()) <= 0) {
            score += 10;
        }
        if (d.getDepartureCode().equalsIgnoreCase(pref.getHomeAirportCode())) {
            score += 10;
            reasons.add("Departs from " + d.getDepartureCode());
        }
        if (pref.isDirectOnly() && d.getStops() == 0) {
            score += 5;
        }

        // 2. Collaborative & implicit feedback -> 18 pts
        if (userArrivals.contains(d.getArrivalCode())) {
            score += 10;
            reasons.add("Based on your recent interest");
        }
        score += Math.min(8, globalPop.getOrDefault(d.getArrivalCode(), 0L) * 2);

        // 3. Context: peak season -> 12 pts
        if (dest != null && Arrays.asList(dest.getBestMonths().split(",")).contains(String.valueOf(month))) {
            score += 12;
            reasons.add("Ideal travel season");
        }

        // 4. Value: discount vs original -> 20 pts
        if (d.getOriginalPrice().compareTo(d.getPrice()) > 0) {
            double pct = d.getOriginalPrice().subtract(d.getPrice()).doubleValue() / d.getOriginalPrice().doubleValue();
            score += Math.min(20, pct * 45);
            if (pct >= 0.30) reasons.add((int) Math.round(pct * 100) + "% below typical fare");
        }

        // 5. Semantic pgvector score -> 10 pts
        score += Math.min(10, semScores.getOrDefault(d.getArrivalCode(), 0.0) * 14);

        // 6. Seat urgency -> 5 pts
        if (d.getAvailableSeats() <= 8) {
            score += 5;
            reasons.add("Only " + d.getAvailableSeats() + " seats left");
        }

        if (reasons.isEmpty()) reasons.add("Great value deal");
        DealDtos.DealDto dto = dealService.toDto(d, airlines, airports, dests);
        return new RecommendationDtos.RecommendedDealDto(dto, (int) Math.min(99, Math.max(35, Math.round(score))),
            reasons.stream().limit(3).toList());
    }

    private boolean isWeekendFriendly(DealDtos.DealDto d) {
        DayOfWeek dow = d.departureTime().atZone(ZoneId.of("Asia/Kolkata")).getDayOfWeek();
        return dow == DayOfWeek.THURSDAY || dow == DayOfWeek.FRIDAY || dow == DayOfWeek.SATURDAY;
    }

    private UserPreference defaultPref() {
        return UserPreference.builder()
            .homeAirportCode("CCU")
            .minBudget(new BigDecimal("1500"))
            .maxBudget(new BigDecimal("7000"))
            .preferredVibes("beaches,hills,heritage,food")
            .build();
    }
}
