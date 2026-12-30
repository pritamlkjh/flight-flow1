package com.flightapp.flightapp.engagement;

import com.flightapp.flightapp.deal.DealDtos;
import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EngagementController {
    private final EngagementService service;

    public record AlertRequest(@NotBlank @Size(min = 3, max = 3) String departureCode,
                               @NotBlank @Size(min = 3, max = 3) String arrivalCode,
                               @NotNull @DecimalMin("500") BigDecimal targetPrice) {}

    public record ReviewRequest(@Min(1) @Max(5) int punctuality, @Min(1) @Max(5) int comfort,
                                @Min(1) @Max(5) int crew, @Min(1) @Max(5) int valueScore, String comment) {}

    public record TicketRequest(String pnr, @NotBlank @Size(max = 160) String subject, @NotBlank String message) {}

    @GetMapping("/watchlist")
    public List<DealDtos.DealDto> watchlist(@AuthenticationPrincipal UserPrincipal principal) {
        return service.getWatchlist(principal.id());
    }

    @PostMapping("/watchlist/{dealId}")
    public Map<String, Object> toggleWatchlist(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long dealId) {
        return service.toggleWatchlist(principal.id(), dealId);
    }

    @GetMapping("/alerts")
    public List<PriceAlert> alerts(@AuthenticationPrincipal UserPrincipal principal) {
        return service.getAlerts(principal.id());
    }

    @PostMapping("/alerts")
    @ResponseStatus(HttpStatus.CREATED)
    public PriceAlert createAlert(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody AlertRequest req) {
        return service.createAlert(principal.id(), req.departureCode(), req.arrivalCode(), req.targetPrice());
    }

    @DeleteMapping("/alerts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAlert(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.deleteAlert(principal.id(), id);
    }

    @GetMapping("/notifications")
    public List<Notification> notifications(@AuthenticationPrincipal UserPrincipal principal) {
        return service.getNotifications(principal.id());
    }

    @PatchMapping("/notifications/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readNotification(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.markNotificationRead(principal.id(), id);
    }

    @GetMapping("/deals/{dealId}/reviews")
    public List<Review> reviews(@PathVariable Long dealId) {
        return service.getReviewsForDeal(dealId);
    }

    @PostMapping("/deals/{dealId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Review addReview(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long dealId, @Valid @RequestBody ReviewRequest req) {
        return service.addReview(principal.id(), dealId, req.punctuality(), req.comfort(), req.crew(), req.valueScore(), req.comment());
    }

    @GetMapping("/support/tickets")
    public List<SupportTicket> myTickets(@AuthenticationPrincipal UserPrincipal principal) {
        return service.getMyTickets(principal.id());
    }

    @PostMapping("/support/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public SupportTicket createTicket(@AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody TicketRequest req) {
        return service.createTicket(principal.id(), req.pnr(), req.subject(), req.message());
    }
}
