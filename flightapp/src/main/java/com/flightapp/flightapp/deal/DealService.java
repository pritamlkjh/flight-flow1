package com.flightapp.flightapp.deal;

import com.flightapp.flightapp.admin.AuditService;
import com.flightapp.flightapp.airport.Airline;
import com.flightapp.flightapp.airport.AirlineRepository;
import com.flightapp.flightapp.airport.Airport;
import com.flightapp.flightapp.airport.AirportRepository;
import com.flightapp.flightapp.common.BusinessRuleException;
import com.flightapp.flightapp.common.PageResponse;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.recommendation.Destination;
import com.flightapp.flightapp.recommendation.DestinationRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DealService {
    private final FlightDealRepository dealRepository;
    private final DealPriceHistoryRepository priceHistoryRepository;
    private final AirlineRepository airlineRepository;
    private final AirportRepository airportRepository;
    private final DestinationRepository destinationRepository;
    private final AuditService auditService;

    public PageResponse<DealDtos.DealDto> searchDeals(
        String from, String to, BigDecimal maxPrice, Integer maxStops,
        String airline, String cabin, String timeBand, String sortBy,
        int page, int size
    ) {
        Sort sort = switch (sortBy != null ? sortBy.toLowerCase() : "price") {
            case "expiry" -> Sort.by(Sort.Direction.ASC, "expiryTime");
            case "duration" -> Sort.by(Sort.Direction.ASC, "durationMinutes");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdAt");
            case "departure" -> Sort.by(Sort.Direction.ASC, "departureTime");
            default -> Sort.by(Sort.Direction.ASC, "price");
        };
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)), sort);

        Specification<FlightDeal> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            preds.add(cb.isFalse(root.get("deleted")));
            preds.add(cb.equal(root.get("status"), DealStatus.LIVE));
            preds.add(cb.greaterThan(root.get("expiryTime"), Instant.now()));
            preds.add(cb.greaterThan(root.get("availableSeats"), 0));
            if (from != null && !from.isBlank()) {
                preds.add(cb.equal(cb.upper(root.get("departureCode")), from.trim().toUpperCase()));
            }
            if (to != null && !to.isBlank()) {
                preds.add(cb.equal(cb.upper(root.get("arrivalCode")), to.trim().toUpperCase()));
            }
            if (maxPrice != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (maxStops != null) {
                preds.add(cb.lessThanOrEqualTo(root.get("stops"), maxStops));
            }
            if (airline != null && !airline.isBlank()) {
                preds.add(cb.equal(cb.upper(root.get("airlineCode")), airline.trim().toUpperCase()));
            }
            if (cabin != null && !cabin.isBlank()) {
                preds.add(cb.equal(cb.upper(root.get("cabinClass")), cabin.trim().toUpperCase()));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Page<FlightDeal> raw = dealRepository.findAll(spec, pageable);
        Map<String, Airline> airlines = airlineMap();
        Map<String, Airport> airports = airportMap();
        Map<String, Destination> destinations = destinationMap();

        List<DealDtos.DealDto> filtered = raw.getContent().stream()
            .filter(d -> matchesTimeBand(d.getDepartureTime(), timeBand))
            .map(d -> toDto(d, airlines, airports, destinations))
            .toList();

        return new PageResponse<>(filtered, raw.getNumber(), raw.getSize(),
            raw.getTotalElements(), raw.getTotalPages(), raw.isLast());
    }

    public DealDtos.DealDto getDealById(Long id) {
        FlightDeal d = dealRepository.findById(id)
            .filter(f -> !f.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        return toDto(d, airlineMap(), airportMap(), destinationMap());
    }

    public DealDtos.PriceAnalysisDto getPriceAnalysis(Long id) {
        FlightDeal deal = dealRepository.findById(id)
            .filter(f -> !f.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        List<DealPriceHistory> hist = priceHistoryRepository.findByRouteKeyOrderByRecordedAtAsc(deal.routeKey());
        List<BigDecimal> prices = new ArrayList<>(hist.stream().map(DealPriceHistory::getPrice).toList());
        if (prices.isEmpty()) prices.add(deal.getOriginalPrice());
        Collections.sort(prices);

        BigDecimal median = prices.get(prices.size() / 2);
        BigDecimal min = prices.get(0);
        BigDecimal max = prices.get(prices.size() - 1);
        QualityEval q = evaluateQuality(deal, median);
        AdviceEval a = evaluateBuyAdvice(deal, median);

        List<DealDtos.PricePointDto> points = hist.stream()
            .map(h -> new DealDtos.PricePointDto(h.getRecordedAt(), h.getPrice(), h.getReason()))
            .toList();
        return new DealDtos.PriceAnalysisDto(deal.getId(), deal.routeKey(), deal.getPrice(),
            median, min, max, q.label(), q.score(), a.advice(), a.reason(), points);
    }

    public List<DealDtos.ConnectingRouteDto> findConnectingRoutes(String from, String to) {
        if (from == null || to == null || from.isBlank() || to.isBlank()) return List.of();
        String origin = from.trim().toUpperCase();
        String dest = to.trim().toUpperCase();
        if (origin.equals(dest)) return List.of();

        List<FlightDeal> active = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now())
            .stream().filter(d -> d.getAvailableSeats() > 0).toList();
        Map<String, List<FlightDeal>> byDeparture = active.stream()
            .collect(Collectors.groupingBy(FlightDeal::getDepartureCode));
        Map<String, Airline> airlines = airlineMap();
        Map<String, Airport> airports = airportMap();
        Map<String, Destination> destinations = destinationMap();

        List<DealDtos.ConnectingRouteDto> results = new ArrayList<>();
        for (FlightDeal leg1 : byDeparture.getOrDefault(origin, List.of())) {
            if (leg1.getArrivalCode().equals(dest)) continue;
            for (FlightDeal leg2 : byDeparture.getOrDefault(leg1.getArrivalCode(), List.of())) {
                if (!leg2.getArrivalCode().equals(dest)) continue;
                long layoverMin = Duration.between(leg1.getArrivalTime(), leg2.getDepartureTime()).toMinutes();
                if (layoverMin >= 45 && layoverMin <= 720) {
                    int totalDur = leg1.getDurationMinutes() + (int) layoverMin + leg2.getDurationMinutes();
                    BigDecimal totalPrice = leg1.getPrice().add(leg2.getPrice());
                    String warn = layoverMin < 90
                        ? "Tight self-transfer (" + layoverMin + "m) — separate PNRs, re-check baggage required."
                        : "Separate PNRs — collect & re-check baggage at " + leg1.getArrivalCode() + ".";
                    results.add(new DealDtos.ConnectingRouteDto(
                        toDto(leg1, airlines, airports, destinations),
                        toDto(leg2, airlines, airports, destinations),
                        (int) layoverMin, totalDur, totalPrice, true, warn));
                }
            }
        }
        results.sort(Comparator.comparing(DealDtos.ConnectingRouteDto::totalPrice));
        return results.stream().limit(8).toList();
    }

    public List<DealDtos.HeatmapCellDto> getPriceHeatmap(String from, String to) {
        String f = from != null ? from.trim().toUpperCase() : "";
        String t = to != null ? to.trim().toUpperCase() : "";
        List<FlightDeal> active = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now())
            .stream()
            .filter(d -> f.isEmpty() || d.getDepartureCode().equals(f))
            .filter(d -> t.isEmpty() || d.getArrivalCode().equals(t))
            .toList();
        LocalDate baseDate = LocalDate.now(ZoneOffset.UTC);
        BigDecimal baseMin = active.stream().map(FlightDeal::getPrice).min(BigDecimal::compareTo)
            .orElse(new BigDecimal("4200"));
        Map<LocalDate, List<FlightDeal>> byDate = active.stream()
            .collect(Collectors.groupingBy(d -> d.getDepartureTime().atZone(ZoneOffset.UTC).toLocalDate()));

        List<DealDtos.HeatmapCellDto> cells = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            LocalDate date = baseDate.plusDays(i);
            List<FlightDeal> onDay = byDate.getOrDefault(date, List.of());
            if (!onDay.isEmpty()) {
                BigDecimal min = onDay.stream().map(FlightDeal::getPrice).min(BigDecimal::compareTo).orElse(baseMin);
                cells.add(new DealDtos.HeatmapCellDto(date, min, onDay.size()));
            } else {
                // Smooth synthetic projection only for days with no scheduled deal
                int dow = date.getDayOfWeek().getValue();
                double factor = (dow == 5 || dow == 7) ? 1.18 : (dow == 2 || dow == 3) ? 0.94 : 1.04;
                BigDecimal est = baseMin.multiply(BigDecimal.valueOf(factor + (i % 3) * 0.03))
                    .setScale(0, RoundingMode.HALF_UP);
                cells.add(new DealDtos.HeatmapCellDto(date, est, 0));
            }
        }
        return cells;
    }

    public List<DealDtos.ExploreDestinationDto> exploreByBudget(String from, BigDecimal maxPrice) {
        String origin = (from == null || from.isBlank()) ? "CCU" : from.trim().toUpperCase();
        Map<String, Airport> airports = airportMap();
        Airport depAirport = airports.getOrDefault(origin, airports.values().stream().findFirst().orElse(null));
        double depLat = depAirport != null ? depAirport.getLatitude() : 22.6547;
        double depLng = depAirport != null ? depAirport.getLongitude() : 88.4467;

        Map<String, List<FlightDeal>> byArrival = dealRepository
            .findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now())
            .stream()
            .filter(d -> d.getAvailableSeats() > 0 && d.getDepartureCode().equals(origin))
            .filter(d -> maxPrice == null || d.getPrice().compareTo(maxPrice) <= 0)
            .collect(Collectors.groupingBy(FlightDeal::getArrivalCode));

        Map<String, Destination> dests = destinationMap();
        List<DealDtos.ExploreDestinationDto> out = new ArrayList<>();
        for (var entry : byArrival.entrySet()) {
            String code = entry.getKey();
            Airport arr = airports.get(code);
            Destination dest = dests.get(code);
            if (arr == null || dest == null) continue;
            FlightDeal cheapest = entry.getValue().stream().min(Comparator.comparing(FlightDeal::getPrice)).orElseThrow();
            out.add(new DealDtos.ExploreDestinationDto(
                code, arr.getCity(), dest.getName(), dest.getRegion(),
                arr.getLatitude(), arr.getLongitude(), depLat, depLng,
                cheapest.getPrice(), entry.getValue().size(), cheapest.getId(),
                splitTags(dest.getVibeTags()), dest.getBestMonths(),
                dest.getAvgDailyBudget(), dest.getDescription()
            ));
        }
        out.sort(Comparator.comparing(DealDtos.ExploreDestinationDto::minPrice));
        return out;
    }

    public List<DealDtos.DealDto> listAllForAdmin() {
        Map<String, Airline> airlines = airlineMap();
        Map<String, Airport> airports = airportMap();
        Map<String, Destination> destinations = destinationMap();
        return dealRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .map(d -> toDto(d, airlines, airports, destinations))
            .toList();
    }

    @Transactional
    public DealDtos.DealDto createDeal(DealDtos.DealRequest req, String actorEmail) {
        validateDealRequest(req);
        checkPriceAnomaly(req.departureCode(), req.arrivalCode(), req.price(), req.confirmAnomaly());

        Airport dep = airportRepository.findById(req.departureCode().toUpperCase())
            .orElseThrow(() -> new BusinessRuleException("INVALID_AIRPORT", "Unknown departure airport code."));
        Airport arr = airportRepository.findById(req.arrivalCode().toUpperCase())
            .orElseThrow(() -> new BusinessRuleException("INVALID_AIRPORT", "Unknown arrival airport code."));

        int duration = (int) Duration.between(req.departureTime(), req.arrivalTime()).toMinutes();
        DealStatus status = req.status() != null ? req.status()
            : (req.publishAt() != null && req.publishAt().isAfter(Instant.now()) ? DealStatus.SCHEDULED : DealStatus.LIVE);

        FlightDeal deal = FlightDeal.builder()
            .flightNumber(req.flightNumber().trim().toUpperCase())
            .airlineCode(req.airlineCode().trim().toUpperCase())
            .departureCode(dep.getCode())
            .arrivalCode(arr.getCode())
            .departureCity(dep.getCity())
            .arrivalCity(arr.getCity())
            .departureTime(req.departureTime())
            .arrivalTime(req.arrivalTime())
            .durationMinutes(duration)
            .stops(req.stops())
            .layoverAirport(req.layoverAirport() != null ? req.layoverAirport().toUpperCase() : null)
            .aircraftType(req.aircraftType() != null && !req.aircraftType().isBlank() ? req.aircraftType() : "Airbus A320neo")
            .cabinClass(req.cabinClass().toUpperCase())
            .cabinBagKg(req.cabinBagKg())
            .checkinBagKg(req.checkinBagKg())
            .originalPrice(req.originalPrice())
            .price(req.price())
            .totalSeats(req.totalSeats())
            .availableSeats(req.totalSeats())
            .status(status)
            .dynamicPricingEnabled(req.dynamicPricingEnabled())
            .minDynamicPrice(req.minDynamicPrice())
            .maxDynamicPrice(req.maxDynamicPrice())
            .publishAt(req.publishAt())
            .expiryTime(req.expiryTime())
            .cancellationPolicyCode(req.cancellationPolicyCode() != null ? req.cancellationPolicyCode().toUpperCase() : "FLEX_STD")
            .aiSummary(buildLocalSummary(dep.getCity(), arr.getCity(), req.originalPrice(), req.price(), req.stops(), req.totalSeats()))
            .build();
        deal = dealRepository.save(deal);
        recordPrice(deal, "ADMIN_CREATE");
        auditService.record(actorEmail, "CREATE_DEAL", "FlightDeal", deal.getId().toString(), null,
            deal.getFlightNumber() + " " + deal.routeKey() + " ₹" + deal.getPrice());
        return toDto(deal, airlineMap(), airportMap(), destinationMap());
    }

    @Transactional
    public DealDtos.DealDto updateDeal(Long id, DealDtos.DealRequest req, String actorEmail) {
        validateDealRequest(req);
        FlightDeal deal = dealRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        String before = deal.getFlightNumber() + " " + deal.routeKey() + " ₹" + deal.getPrice() + " [" + deal.getStatus() + "]";
        checkPriceAnomaly(req.departureCode(), req.arrivalCode(), req.price(), req.confirmAnomaly());

        Airport dep = airportRepository.findById(req.departureCode().toUpperCase())
            .orElseThrow(() -> new BusinessRuleException("INVALID_AIRPORT", "Unknown departure airport code."));
        Airport arr = airportRepository.findById(req.arrivalCode().toUpperCase())
            .orElseThrow(() -> new BusinessRuleException("INVALID_AIRPORT", "Unknown arrival airport code."));

        boolean priceChanged = deal.getPrice().compareTo(req.price()) != 0;
        int booked = Math.max(0, deal.getTotalSeats() - deal.getAvailableSeats());

        deal.setFlightNumber(req.flightNumber().trim().toUpperCase());
        deal.setAirlineCode(req.airlineCode().trim().toUpperCase());
        deal.setDepartureCode(dep.getCode());
        deal.setArrivalCode(arr.getCode());
        deal.setDepartureCity(dep.getCity());
        deal.setArrivalCity(arr.getCity());
        deal.setDepartureTime(req.departureTime());
        deal.setArrivalTime(req.arrivalTime());
        deal.setDurationMinutes((int) Duration.between(req.departureTime(), req.arrivalTime()).toMinutes());
        deal.setStops(req.stops());
        deal.setLayoverAirport(req.layoverAirport() != null ? req.layoverAirport().toUpperCase() : null);
        deal.setAircraftType(req.aircraftType() != null && !req.aircraftType().isBlank() ? req.aircraftType() : deal.getAircraftType());
        deal.setCabinClass(req.cabinClass().toUpperCase());
        deal.setCabinBagKg(req.cabinBagKg());
        deal.setCheckinBagKg(req.checkinBagKg());
        deal.setOriginalPrice(req.originalPrice());
        deal.setPrice(req.price());
        deal.setTotalSeats(Math.max(req.totalSeats(), booked));
        deal.setAvailableSeats(Math.max(0, deal.getTotalSeats() - booked));
        deal.setExpiryTime(req.expiryTime());
        deal.setDynamicPricingEnabled(req.dynamicPricingEnabled());
        deal.setMinDynamicPrice(req.minDynamicPrice());
        deal.setMaxDynamicPrice(req.maxDynamicPrice());
        deal.setPublishAt(req.publishAt());
        if (req.status() != null) deal.setStatus(req.status());
        if (req.cancellationPolicyCode() != null) deal.setCancellationPolicyCode(req.cancellationPolicyCode().toUpperCase());
        deal.setAiSummary(buildLocalSummary(dep.getCity(), arr.getCity(), req.originalPrice(), req.price(), req.stops(), deal.getAvailableSeats()));
        deal.setUpdatedAt(Instant.now());

        deal = dealRepository.save(deal);
        if (priceChanged) recordPrice(deal, "ADMIN_UPDATE");
        auditService.record(actorEmail, "UPDATE_DEAL", "FlightDeal", deal.getId().toString(), before,
            deal.getFlightNumber() + " " + deal.routeKey() + " ₹" + deal.getPrice() + " [" + deal.getStatus() + "]");
        return toDto(deal, airlineMap(), airportMap(), destinationMap());
    }

    @Transactional
    public DealDtos.DealDto updateStatus(Long id, DealStatus status, String actorEmail) {
        FlightDeal deal = dealRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        String before = deal.getStatus().name();
        deal.setStatus(status);
        deal.setUpdatedAt(Instant.now());
        deal = dealRepository.save(deal);
        auditService.record(actorEmail, "STATUS_CHANGE", "FlightDeal", id.toString(), before, status.name());
        return toDto(deal, airlineMap(), airportMap(), destinationMap());
    }

    @Transactional
    public void softDelete(Long id, String actorEmail) {
        FlightDeal deal = dealRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        deal.setDeleted(true);
        deal.setStatus(DealStatus.ARCHIVED);
        deal.setUpdatedAt(Instant.now());
        dealRepository.save(deal);
        auditService.record(actorEmail, "SOFT_DELETE_DEAL", "FlightDeal", id.toString(), "ACTIVE", "ARCHIVED");
    }

    @Transactional
    public DealDtos.DealDto restore(Long id, String actorEmail) {
        FlightDeal deal = dealRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + id));
        deal.setDeleted(false);
        deal.setStatus(deal.getExpiryTime().isAfter(Instant.now()) ? DealStatus.LIVE : DealStatus.EXPIRED);
        deal.setUpdatedAt(Instant.now());
        deal = dealRepository.save(deal);
        auditService.record(actorEmail, "RESTORE_DEAL", "FlightDeal", id.toString(), "ARCHIVED", deal.getStatus().name());
        return toDto(deal, airlineMap(), airportMap(), destinationMap());
    }

    public void recordPrice(FlightDeal deal, String reason) {
        priceHistoryRepository.save(DealPriceHistory.builder()
            .dealId(deal.getId())
            .routeKey(deal.routeKey())
            .price(deal.getPrice())
            .reason(reason)
            .build());
    }

    public DealDtos.DealDto toDto(FlightDeal d, Map<String, Airline> airlines, Map<String, Airport> airports, Map<String, Destination> destinations) {
        Airline al = airlines.get(d.getAirlineCode());
        Airport dep = airports.get(d.getDepartureCode());
        Airport arr = airports.get(d.getArrivalCode());
        Destination dest = destinations.get(d.getArrivalCode());
        int discountPct = 0;
        if (d.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0 && d.getOriginalPrice().compareTo(d.getPrice()) > 0) {
            discountPct = d.getOriginalPrice().subtract(d.getPrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(d.getOriginalPrice(), 0, RoundingMode.HALF_UP).intValue();
        }
        QualityEval q = evaluateQuality(d, d.getOriginalPrice().multiply(new BigDecimal("0.88")));
        AdviceEval a = evaluateBuyAdvice(d, d.getOriginalPrice().multiply(new BigDecimal("0.88")));

        return new DealDtos.DealDto(
            d.getId(), d.getFlightNumber(), d.getAirlineCode(),
            al != null ? al.getName() : d.getAirlineCode(),
            al != null ? al.getAccentColor() : "#2f7df6",
            d.getDepartureCode(), d.getArrivalCode(), d.getDepartureCity(), d.getArrivalCity(),
            d.getDepartureTime(), d.getArrivalTime(), d.getDurationMinutes(), d.getStops(), d.getLayoverAirport(),
            d.getAircraftType(), d.getCabinClass(), d.getCabinBagKg(), d.getCheckinBagKg(),
            d.getOriginalPrice(), d.getPrice(), discountPct,
            d.getStudentDiscountPct(), d.getSeniorDiscountPct(), d.getArmedForcesDiscountPct(),
            d.getTotalSeats(), d.getAvailableSeats(), d.getStatus(),
            d.isDynamicPricingEnabled(), d.getMinDynamicPrice(), d.getMaxDynamicPrice(),
            d.getExpiryTime(), d.getCancellationPolicyCode(), d.getAiSummary(),
            q.label(), q.score(), a.advice(), a.reason(),
            dest != null ? splitTags(dest.getVibeTags()) : List.of(),
            arr != null ? arr.getLatitude() : 20.59, arr != null ? arr.getLongitude() : 78.96,
            dep != null ? dep.getLatitude() : 22.65, dep != null ? dep.getLongitude() : 88.44
        );
    }

    public QualityEval evaluateQuality(FlightDeal d, BigDecimal median) {
        if (median == null || median.compareTo(BigDecimal.ZERO) <= 0) return new QualityEval("FAIR", 70);
        double ratio = d.getPrice().doubleValue() / median.doubleValue();
        if (ratio <= 0.78) return new QualityEval("GREAT_DEAL", 94);
        if (ratio <= 0.90) return new QualityEval("GOOD_DEAL", 84);
        if (ratio <= 1.05) return new QualityEval("FAIR", 68);
        return new QualityEval("HIGH", 42);
    }

    public AdviceEval evaluateBuyAdvice(FlightDeal d, BigDecimal median) {
        long hoursLeft = Duration.between(Instant.now(), d.getExpiryTime()).toHours();
        double seatRatio = d.getTotalSeats() > 0 ? (double) d.getAvailableSeats() / d.getTotalSeats() : 1.0;
        double priceRatio = (median != null && median.compareTo(BigDecimal.ZERO) > 0)
            ? d.getPrice().doubleValue() / median.doubleValue() : 1.0;
        if (priceRatio <= 0.85 || seatRatio <= 0.30 || hoursLeft <= 24) {
            String reason = seatRatio <= 0.30 ? "Low seats remaining (" + d.getAvailableSeats() + " left)"
                : hoursLeft <= 24 ? "Deal expires in " + Math.max(1, hoursLeft) + "h"
                : "Priced well below typical route median";
            return new AdviceEval("BOOK_NOW", reason);
        }
        return new AdviceEval("MONITOR", "Good inventory available; keep on watchlist for price drops.");
    }

    private void validateDealRequest(DealDtos.DealRequest req) {
        if (req.departureCode().equalsIgnoreCase(req.arrivalCode())) {
            throw new BusinessRuleException("SAME_AIRPORT", "Departure and arrival airports must be different.");
        }
        if (!req.arrivalTime().isAfter(req.departureTime())) {
            throw new BusinessRuleException("INVALID_SCHEDULE", "Arrival time must be after departure time.");
        }
        if (req.originalPrice().compareTo(req.price()) < 0) {
            throw new BusinessRuleException("INVALID_PRICE", "Original price should be >= deal price.");
        }
    }

    private void checkPriceAnomaly(String dep, String arr, BigDecimal price, boolean confirmAnomaly) {
        if (confirmAnomaly) return;
        String routeKey = dep.toUpperCase() + "-" + arr.toUpperCase();
        List<DealPriceHistory> hist = priceHistoryRepository.findByRouteKeyOrderByRecordedAtAsc(routeKey);
        if (hist.isEmpty()) return;
        List<BigDecimal> vals = hist.stream().map(DealPriceHistory::getPrice).sorted().toList();
        BigDecimal median = vals.get(vals.size() / 2);
        if (price.compareTo(median.multiply(new BigDecimal("0.35"))) < 0) {
            throw new BusinessRuleException("PRICE_ANOMALY",
                "Fat-finger price guardrail: ₹" + price + " is <35% of route median ₹" + median
                    + ". Re-submit with confirmAnomaly=true if intentional.");
        }
    }

    private boolean matchesTimeBand(Instant departureTime, String timeBand) {
        if (timeBand == null || timeBand.isBlank() || timeBand.equalsIgnoreCase("ALL")) return true;
        int hour = departureTime.atZone(ZoneId.of("Asia/Kolkata")).getHour();
        return switch (timeBand.toUpperCase()) {
            case "MORNING" -> hour >= 5 && hour < 12;
            case "AFTERNOON" -> hour >= 12 && hour < 17;
            case "EVENING" -> hour >= 17 && hour < 22;
            case "REDEYE" -> hour >= 22 || hour < 5;
            default -> true;
        };
    }

    private String buildLocalSummary(String dep, String arr, BigDecimal orig, BigDecimal price, int stops, int seats) {
        int pct = orig.compareTo(BigDecimal.ZERO) > 0
            ? orig.subtract(price).multiply(BigDecimal.valueOf(100)).divide(orig, 0, RoundingMode.HALF_UP).intValue() : 0;
        String stopText = stops == 0 ? "non-stop" : stops + "-stop";
        return pct + "% off " + stopText + " " + dep + "–" + arr + " fare; " + seats + " seats available.";
    }

    public Map<String, Airline> airlineMap() {
        return airlineRepository.findAll().stream().collect(Collectors.toMap(Airline::getCode, a -> a));
    }

    public Map<String, Airport> airportMap() {
        return airportRepository.findAll().stream().collect(Collectors.toMap(Airport::getCode, a -> a));
    }

    public Map<String, Destination> destinationMap() {
        return destinationRepository.findAll().stream().collect(Collectors.toMap(Destination::getAirportCode, d -> d));
    }

    public List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) return List.of();
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isBlank()).toList();
    }

    public record QualityEval(String label, int score) {}
    public record AdviceEval(String advice, String reason) {}
}
