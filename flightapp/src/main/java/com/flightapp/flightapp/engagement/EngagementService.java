package com.flightapp.flightapp.engagement;

import com.flightapp.flightapp.booking.BookingRepository;
import com.flightapp.flightapp.common.BusinessRuleException;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.DealDtos;
import com.flightapp.flightapp.deal.DealService;
import com.flightapp.flightapp.deal.DealStatus;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.recommendation.RecommendationDtos;
import com.flightapp.flightapp.recommendation.RecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EngagementService {
    private final WatchlistRepository watchlistRepository;
    private final PriceAlertRepository priceAlertRepository;
    private final NotificationRepository notificationRepository;
    private final ReviewRepository reviewRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final FlightDealRepository dealRepository;
    private final BookingRepository bookingRepository;
    private final DealService dealService;
    private final RecommendationService recommendationService;

    public List<DealDtos.DealDto> getWatchlist(Long userId) {
        var airlines = dealService.airlineMap();
        var airports = dealService.airportMap();
        var dests = dealService.destinationMap();
        return watchlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(w -> dealRepository.findById(w.getDealId()).orElse(null))
            .filter(d -> d != null && !d.isDeleted())
            .map(d -> dealService.toDto(d, airlines, airports, dests))
            .toList();
    }

    @Transactional
    public Map<String, Object> toggleWatchlist(Long userId, Long dealId) {
        FlightDeal deal = dealRepository.findById(dealId)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        var existing = watchlistRepository.findByUserIdAndDealId(userId, dealId);
        if (existing.isPresent()) {
            watchlistRepository.delete(existing.get());
            return Map.of("saved", false);
        }
        watchlistRepository.save(WatchlistItem.builder().userId(userId).dealId(dealId).build());
        recommendationService.recordInteraction(userId,
            new RecommendationDtos.InteractionRequest(dealId, deal.getArrivalCode(), "WISHLIST"));
        return Map.of("saved", true);
    }

    public List<PriceAlert> getAlerts(Long userId) { return priceAlertRepository.findByUserIdOrderByCreatedAtDesc(userId); }

    @Transactional
    public PriceAlert createAlert(Long userId, String dep, String arr, BigDecimal targetPrice) {
        return priceAlertRepository.save(PriceAlert.builder()
            .userId(userId)
            .departureCode(dep.trim().toUpperCase())
            .arrivalCode(arr.trim().toUpperCase())
            .targetPrice(targetPrice)
            .build());
    }

    @Transactional
    public void deleteAlert(Long userId, Long alertId) {
        PriceAlert a = priceAlertRepository.findById(alertId)
            .orElseThrow(() -> new ResourceNotFoundException("Alert not found."));
        if (!a.getUserId().equals(userId)) throw new BusinessRuleException("FORBIDDEN", "Not your alert.");
        priceAlertRepository.delete(a);
    }

    @Transactional
    public void checkPriceAlerts() {
        List<FlightDeal> live = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now());
        for (PriceAlert alert : priceAlertRepository.findByActiveTrue()) {
            live.stream()
                .filter(d -> d.getDepartureCode().equals(alert.getDepartureCode())
                    && d.getArrivalCode().equals(alert.getArrivalCode())
                    && d.getPrice().compareTo(alert.getTargetPrice()) <= 0)
                .findFirst()
                .ifPresent(match -> {
                    alert.setActive(false);
                    alert.setTriggeredAt(Instant.now());
                    priceAlertRepository.save(alert);
                    notifyUser(alert.getUserId(), "Price Drop Alert!",
                        match.getDepartureCode() + " → " + match.getArrivalCode() + " is now ₹" + match.getPrice()
                            + " (below your target ₹" + alert.getTargetPrice() + ").",
                        "PRICE_DROP", "/deals/" + match.getId());
                });
        }
    }

    public List<Notification> getNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void markNotificationRead(Long userId, Long id) {
        notificationRepository.findById(id).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    public void notifyUser(Long userId, String title, String message, String category, String linkUrl) {
        notificationRepository.save(Notification.builder()
            .userId(userId).title(title).message(message).category(category).linkUrl(linkUrl).build());
    }

    public List<Review> getReviewsForDeal(Long dealId) {
        FlightDeal d = dealRepository.findById(dealId).orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        return reviewRepository.findByRouteKeyOrderByCreatedAtDesc(d.routeKey());
    }

    @Transactional
    public Review addReview(Long userId, Long dealId, int punctuality, int comfort, int crew, int valueScore, String comment) {
        FlightDeal d = dealRepository.findById(dealId).orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        if (!bookingRepository.existsByUserIdAndDealIdAndStatus(userId, dealId, "CONFIRMED")) {
            throw new BusinessRuleException("BOOKING_REQUIRED", "Only travelers with a confirmed booking on this flight can submit a review.");
        }
        return reviewRepository.save(Review.builder()
            .userId(userId).dealId(dealId).routeKey(d.routeKey())
            .punctuality(punctuality).comfort(comfort).crew(crew).valueScore(valueScore)
            .comment(comment).build());
    }

    public List<SupportTicket> getMyTickets(Long userId) { return supportTicketRepository.findByUserIdOrderByCreatedAtDesc(userId); }
    public List<SupportTicket> getAllTickets() { return supportTicketRepository.findAllByOrderByCreatedAtDesc(); }

    @Transactional
    public SupportTicket createTicket(Long userId, String pnr, String subject, String message) {
        return supportTicketRepository.save(SupportTicket.builder()
            .userId(userId).pnr(pnr).subject(subject).message(message).build());
    }

    @Transactional
    public SupportTicket resolveTicket(Long ticketId, String status, String adminNote) {
        SupportTicket t = supportTicketRepository.findById(ticketId)
            .orElseThrow(() -> new ResourceNotFoundException("Ticket not found."));
        t.setStatus(status.toUpperCase());
        t.setAdminNote(adminNote);
        t.setUpdatedAt(Instant.now());
        t = supportTicketRepository.save(t);
        notifyUser(t.getUserId(), "Support Ticket Updated: " + t.getSubject(),
            "Status: " + t.getStatus() + (adminNote != null ? " — " + adminNote : ""), "SUPPORT", "/profile");
        return t;
    }
}
