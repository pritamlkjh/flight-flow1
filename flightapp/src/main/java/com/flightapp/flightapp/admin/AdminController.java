package com.flightapp.flightapp.admin;

import com.flightapp.flightapp.auth.AuthDtos;
import com.flightapp.flightapp.auth.User;
import com.flightapp.flightapp.auth.UserRepository;
import com.flightapp.flightapp.booking.*;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.*;
import com.flightapp.flightapp.engagement.EngagementService;
import com.flightapp.flightapp.engagement.SupportTicket;
import com.flightapp.flightapp.promo.PromoCode;
import com.flightapp.flightapp.promo.PromoCodeRepository;
import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {
    private final DealService dealService;
    private final FlightDealRepository dealRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final PromoCodeRepository promoCodeRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final FeatureFlagRepository featureFlagRepository;
    private final UserRepository userRepository;
    private final WalletTransactionRepository walletTxRepository;
    private final EngagementService engagementService;

    public record PromoRequest(@NotBlank String code, @NotBlank String description, @NotBlank String discountType,
                               @NotNull @DecimalMin("1") BigDecimal discountValue, BigDecimal maxDiscount,
                               @NotNull @DecimalMin("0") BigDecimal minOrderAmount, String bankBinPrefix,
                               @Min(1) int maxUses, @NotNull Instant expiresAt) {}
    public record FlagRequest(boolean enabled) {}
    public record FlightStatusRequest(@NotBlank String flightStatus) {}
    public record WalletCreditRequest(@NotNull @DecimalMin("1") BigDecimal amount, @NotBlank String reason) {}
    public record ResolveTicketRequest(@NotBlank String status, String adminNote) {}
    public record RouteRevenue(String route, BigDecimal revenue, long bookings) {}
    public record AnalyticsDto(long totalDeals, long liveDeals, long totalBookings, long confirmedBookings,
                               long cancelledBookings, BigDecimal totalRevenue, BigDecimal avgOrderValue,
                               int avgOccupancyPct, List<RouteRevenue> topRoutes) {}

    @GetMapping("/deals")
    public List<DealDtos.DealDto> listDeals() {
        return dealService.listAllForAdmin();
    }

    @PostMapping("/deals")
    @ResponseStatus(HttpStatus.CREATED)
    public DealDtos.DealDto createDeal(@Valid @RequestBody DealDtos.DealRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        return dealService.createDeal(req, principal.email());
    }

    @PutMapping("/deals/{id}")
    public DealDtos.DealDto updateDeal(@PathVariable Long id, @Valid @RequestBody DealDtos.DealRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        return dealService.updateDeal(id, req, principal.email());
    }

    @PatchMapping("/deals/{id}/status")
    public DealDtos.DealDto updateStatus(@PathVariable Long id, @Valid @RequestBody DealDtos.DealStatusRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        return dealService.updateStatus(id, req.status(), principal.email());
    }

    @DeleteMapping("/deals/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void softDelete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        dealService.softDelete(id, principal.email());
    }

    @PostMapping("/deals/{id}/restore")
    public DealDtos.DealDto restore(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return dealService.restore(id, principal.email());
    }

    @GetMapping("/bookings")
    public List<BookingDtos.BookingDto> allBookings() {
        return bookingRepository.findTop100ByOrderByBookedAtDesc().stream().map(bookingService::toDto).toList();
    }

    @PatchMapping("/bookings/{pnr}/flight-status")
    @Transactional
    public BookingDtos.BookingDto setFlightStatus(@PathVariable String pnr, @Valid @RequestBody FlightStatusRequest req,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        Booking b = bookingRepository.findByPnrIgnoreCase(pnr)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        String before = b.getFlightStatus();
        b.setFlightStatus(req.flightStatus().toUpperCase());
        b.setUpdatedAt(Instant.now());
        bookingRepository.save(b);
        auditService.record(principal.email(), "FLIGHT_STATUS_UPDATE", "Booking", b.getPnr(), before, b.getFlightStatus());
        if ("DELAYED".equalsIgnoreCase(b.getFlightStatus())) {
            engagementService.notifyUser(b.getUserId(), "Flight Delayed: " + b.getPnr(),
                "Status changed to DELAYED. If you added Delay Insurance, you can claim ₹1,500 instant payout in My Bookings.",
                "DISRUPTION", "/my-bookings");
        }
        return bookingService.toDto(b);
    }

    @GetMapping("/analytics")
    public AnalyticsDto analytics() {
        List<FlightDeal> deals = dealRepository.findByDeletedFalseOrderByCreatedAtDesc();
        long liveDeals = deals.stream().filter(d -> d.getStatus() == DealStatus.LIVE && d.getExpiryTime().isAfter(Instant.now())).count();
        List<Booking> bookings = bookingRepository.findAll();
        List<Booking> confirmed = bookings.stream().filter(b -> "CONFIRMED".equals(b.getStatus())).toList();
        long cancelled = bookings.stream().filter(b -> "CANCELLED".equals(b.getStatus())).count();
        BigDecimal revenue = confirmed.stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal aov = confirmed.isEmpty() ? BigDecimal.ZERO
            : revenue.divide(BigDecimal.valueOf(confirmed.size()), 0, java.math.RoundingMode.HALF_UP);

        int totalCap = deals.stream().mapToInt(FlightDeal::getTotalSeats).sum();
        int bookedSeats = deals.stream().mapToInt(d -> Math.max(0, d.getTotalSeats() - d.getAvailableSeats())).sum();
        int occupancy = totalCap > 0 ? (int) Math.round((bookedSeats * 100.0) / totalCap) : 0;

        Map<Long, FlightDeal> dealMap = dealRepository.findAll().stream().collect(Collectors.toMap(FlightDeal::getId, d -> d));
        Map<String, List<Booking>> byRoute = confirmed.stream()
            .filter(b -> dealMap.containsKey(b.getDealId()))
            .collect(Collectors.groupingBy(b -> dealMap.get(b.getDealId()).routeKey()));
        List<RouteRevenue> topRoutes = byRoute.entrySet().stream()
            .map(e -> new RouteRevenue(e.getKey(),
                e.getValue().stream().map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                e.getValue().size()))
            .sorted(Comparator.comparing(RouteRevenue::revenue).reversed())
            .limit(6).toList();

        return new AnalyticsDto(deals.size(), liveDeals, bookings.size(), confirmed.size(), cancelled,
            revenue, aov, occupancy, topRoutes);
    }

    @GetMapping("/promos")
    public List<PromoCode> listPromos() { return promoCodeRepository.findAll(); }

    @PostMapping("/promos")
    @ResponseStatus(HttpStatus.CREATED)
    public PromoCode createPromo(@Valid @RequestBody PromoRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        PromoCode p = promoCodeRepository.save(PromoCode.builder()
            .code(req.code().trim().toUpperCase())
            .description(req.description().trim())
            .discountType(req.discountType().toUpperCase())
            .discountValue(req.discountValue())
            .maxDiscount(req.maxDiscount())
            .minOrderAmount(req.minOrderAmount())
            .bankBinPrefix(req.bankBinPrefix())
            .maxUses(req.maxUses())
            .expiresAt(req.expiresAt())
            .active(true)
            .build());
        auditService.record(principal.email(), "CREATE_PROMO", "PromoCode", p.getCode(), null, p.getDescription());
        return p;
    }

    @GetMapping("/audit-logs")
    public List<AuditLog> auditLogs() { return auditLogRepository.findTop100ByOrderByCreatedAtDesc(); }

    @GetMapping("/feature-flags")
    public List<FeatureFlag> flags() { return featureFlagRepository.findAll(); }

    @PutMapping("/feature-flags/{key}")
    public FeatureFlag setFlag(@PathVariable String key, @RequestBody FlagRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        FeatureFlag f = featureFlagRepository.findById(key)
            .orElseThrow(() -> new ResourceNotFoundException("Feature flag not found: " + key));
        boolean prev = f.isEnabled();
        f.setEnabled(req.enabled());
        f.setUpdatedAt(Instant.now());
        f = featureFlagRepository.save(f);
        auditService.record(principal.email(), "TOGGLE_FLAG", "FeatureFlag", key, String.valueOf(prev), String.valueOf(req.enabled()));
        return f;
    }

    @GetMapping("/users")
    public List<AuthDtos.UserDto> listUsers() {
        return userRepository.findAll().stream().map(AuthDtos.UserDto::from).toList();
    }

    @PostMapping("/users/{userId}/wallet-credit")
    @Transactional
    public AuthDtos.UserDto creditWallet(@PathVariable Long userId, @Valid @RequestBody WalletCreditRequest req,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        User u = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setWalletBalance(u.getWalletBalance().add(req.amount()));
        userRepository.save(u);
        walletTxRepository.save(WalletTransaction.builder()
            .userId(userId).amount(req.amount()).txType("GOODWILL_CREDIT")
            .referenceCode("ADMIN-" + principal.id()).description(req.reason()).build());
        auditService.record(principal.email(), "WALLET_CREDIT", "User", userId.toString(), null, "₹" + req.amount() + " " + req.reason());
        return AuthDtos.UserDto.from(u);
    }

    @GetMapping("/tickets")
    public List<SupportTicket> tickets() { return engagementService.getAllTickets(); }

    @PatchMapping("/tickets/{id}")
    public SupportTicket resolveTicket(@PathVariable Long id, @Valid @RequestBody ResolveTicketRequest req) {
        return engagementService.resolveTicket(id, req.status(), req.adminNote());
    }
}
