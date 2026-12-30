package com.flightapp.flightapp.booking;

import com.flightapp.flightapp.admin.AuditService;
import com.flightapp.flightapp.auth.User;
import com.flightapp.flightapp.auth.UserRepository;
import com.flightapp.flightapp.common.BusinessRuleException;
import com.flightapp.flightapp.common.ConflictException;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.*;
import com.flightapp.flightapp.promo.PromoService;
import com.flightapp.flightapp.recommendation.RecommendationDtos;
import com.flightapp.flightapp.recommendation.RecommendationService;
import com.flightapp.flightapp.seat.Seat;
import com.flightapp.flightapp.seat.SeatRepository;
import com.flightapp.flightapp.seat.SeatService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BookingService {
    private static final String PNR_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final WalletTransactionRepository walletTxRepository;
    private final FlightDealRepository dealRepository;
    private final UserRepository userRepository;
    private final SeatRepository seatRepository;
    private final SeatService seatService;
    private final PromoService promoService;
    private final DealService dealService;
    private final RecommendationService recommendationService;
    private final AuditService auditService;

    @Value("${app.payment.provider:sandbox}")
    private String paymentProvider;

    public BookingDtos.VerifyFareResponse verifyFare(BookingDtos.VerifyFareRequest req) {
        FlightDeal deal = dealRepository.findById(req.dealId())
            .filter(d -> !d.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        boolean changed = deal.getPrice().compareTo(req.expectedUnitPrice()) != 0;
        String msg = deal.getAvailableSeats() < req.seatCount()
            ? "Only " + deal.getAvailableSeats() + " seat(s) left."
            : changed ? "Fare updated from ₹" + req.expectedUnitPrice() + " to ₹" + deal.getPrice() + "."
            : "Fare verified and seats available.";
        return new BookingDtos.VerifyFareResponse(changed, deal.getPrice(), deal.getAvailableSeats(), msg);
    }

    @Transactional
    public BookingDtos.BookingDto createBooking(Long userId, BookingDtos.BookingRequest req, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<Booking> existing = bookingRepository.findByIdempotencyKey(idempotencyKey.trim());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        FlightDeal deal = dealRepository.findById(req.dealId())
            .filter(d -> !d.isDeleted())
            .orElseThrow(() -> new ResourceNotFoundException("Flight deal not found."));

        if (deal.getStatus() != DealStatus.LIVE || deal.getExpiryTime().isBefore(Instant.now())) {
            throw new BusinessRuleException("DEAL_EXPIRED", "This deal has expired or is no longer live.");
        }

        // Fare-change guard
        if (req.expectedUnitPrice() != null && deal.getPrice().compareTo(req.expectedUnitPrice()) != 0) {
            throw new ConflictException("FARE_CHANGED",
                "Fare changed from ₹" + req.expectedUnitPrice() + " to ₹" + deal.getPrice() + ". Please confirm the updated fare.");
        }

        // Validate Adult / Child / Infant rules
        long adults = req.passengers().stream().filter(p -> "ADULT".equalsIgnoreCase(p.passengerType())).count();
        long infants = req.passengers().stream().filter(p -> "INFANT".equalsIgnoreCase(p.passengerType())).count();
        int seatsNeeded = (int) req.passengers().stream().filter(p -> !"INFANT".equalsIgnoreCase(p.passengerType())).count();
        if (adults < 1) {
            throw new BusinessRuleException("ADULT_REQUIRED", "At least one adult passenger is required.");
        }
        if (infants > adults) {
            throw new BusinessRuleException("INFANT_LIMIT", "Maximum one lap infant is allowed per adult.");
        }
        if (seatsNeeded > deal.getAvailableSeats()) {
            throw new ConflictException("INSUFFICIENT_SEATS", "Only " + deal.getAvailableSeats() + " seat(s) left on this flight.");
        }

        // Fare breakdown calculation
        String specialFare = req.specialFareType() != null ? req.specialFareType().toUpperCase() : "REGULAR";
        int specialPct = switch (specialFare) {
            case "STUDENT" -> deal.getStudentDiscountPct();
            case "SENIOR" -> deal.getSeniorDiscountPct();
            case "ARMED_FORCES" -> deal.getArmedForcesDiscountPct();
            default -> 0;
        };
        BigDecimal unitFare = deal.getPrice().multiply(BigDecimal.valueOf(100 - specialPct))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal baseFare = unitFare.multiply(BigDecimal.valueOf(seatsNeeded))
            .add(new BigDecimal("1500.00").multiply(BigDecimal.valueOf(infants)));
        BigDecimal taxes = baseFare.multiply(new BigDecimal("0.12")).setScale(2, RoundingMode.HALF_UP)
            .add(new BigDecimal("299.00")); // convenience & airport fee

        // Validate & price seats
        List<Seat> allSeats = seatService.getOrCreateSeats(deal.getId());
        Map<String, Seat> seatByCode = new HashMap<>();
        allSeats.forEach(s -> seatByCode.put(s.getSeatCode(), s));
        BigDecimal seatFees = BigDecimal.ZERO;
        List<Seat> assignedSeats = new ArrayList<>();
        Set<String> pickedCodes = new HashSet<>();

        for (BookingDtos.PassengerInput pi : req.passengers()) {
            if ("INFANT".equalsIgnoreCase(pi.passengerType())) continue;
            if (pi.seatCode() != null && !pi.seatCode().isBlank()) {
                String code = pi.seatCode().trim().toUpperCase();
                if (!pickedCodes.add(code)) {
                    throw new BusinessRuleException("DUPLICATE_SEAT", "Duplicate seat selected: " + code);
                }
                Seat seat = seatByCode.get(code);
                if (seat == null) throw new BusinessRuleException("INVALID_SEAT", "Unknown seat: " + code);
                if ("BOOKED".equals(seat.getStatus())) throw new ConflictException("SEAT_BOOKED", "Seat " + code + " is already booked.");
                if ("HELD".equals(seat.getStatus()) && seat.getHeldUntil() != null && seat.getHeldUntil().isAfter(Instant.now())
                    && !userId.equals(seat.getHeldByUserId())) {
                    throw new ConflictException("SEAT_HELD", "Seat " + code + " is held by another traveler.");
                }
                seatFees = seatFees.add(seat.getExtraFee());
                assignedSeats.add(seat);
            }
        }

        // Add-ons
        BigDecimal bagCost = switch (req.extraBaggageKg()) {
            case 5 -> new BigDecimal("750.00");
            case 10 -> new BigDecimal("1400.00");
            case 15 -> new BigDecimal("1950.00");
            default -> BigDecimal.ZERO;
        };
        BigDecimal mealCost = BigDecimal.ZERO;
        for (BookingDtos.PassengerInput pi : req.passengers()) {
            if (pi.mealPreference() != null && !pi.mealPreference().equalsIgnoreCase("NONE")) {
                mealCost = mealCost.add(new BigDecimal("350.00"));
            }
        }
        BigDecimal addons = bagCost.add(mealCost)
            .add(req.priorityBoarding() ? new BigDecimal("499.00").multiply(BigDecimal.valueOf(seatsNeeded)) : BigDecimal.ZERO)
            .add(req.delayInsurance() ? new BigDecimal("299.00").multiply(BigDecimal.valueOf(seatsNeeded)) : BigDecimal.ZERO);

        BigDecimal subtotal = baseFare.add(taxes).add(addons).add(seatFees);
        BigDecimal promoDiscount = promoService.evaluateDiscount(req.promoCode(), subtotal, req.cardBin(), false);
        BigDecimal total = subtotal.subtract(promoDiscount).max(BigDecimal.ZERO);

        // Payment outcome simulation for sandbox testing
        String outcome = req.paymentOutcome() != null ? req.paymentOutcome().toUpperCase() : "SUCCESS";
        if ("DECLINED".equals(outcome)) {
            throw new BusinessRuleException("PAYMENT_DECLINED", "Sandbox payment was declined. Your seats were not charged.");
        }

        BigDecimal walletUsed = BigDecimal.ZERO;
        if (req.useWallet() && user.getWalletBalance().compareTo(BigDecimal.ZERO) > 0) {
            walletUsed = user.getWalletBalance().min(total);
        }
        BigDecimal payable = total.subtract(walletUsed);
        String bookingStatus = "PENDING".equals(outcome) ? "PENDING_PAYMENT" : "CONFIRMED";

        // Commit promo, wallet, inventory & seats
        if ("CONFIRMED".equals(bookingStatus)) {
            promoService.evaluateDiscount(req.promoCode(), subtotal, req.cardBin(), true);
            if (walletUsed.compareTo(BigDecimal.ZERO) > 0) {
                user.setWalletBalance(user.getWalletBalance().subtract(walletUsed));
            }
            user.setLoyaltyPoints(user.getLoyaltyPoints() + total.divide(BigDecimal.valueOf(20), 0, RoundingMode.DOWN).intValue());
            userRepository.save(user);
        }

        deal.setAvailableSeats(deal.getAvailableSeats() - seatsNeeded);
        if (deal.getAvailableSeats() == 0) deal.setStatus(DealStatus.SOLD_OUT);
        deal.setUpdatedAt(Instant.now());
        dealRepository.save(deal);

        String pnr = generatePnr();
        Booking booking = Booking.builder()
            .pnr(pnr)
            .idempotencyKey(idempotencyKey != null && !idempotencyKey.isBlank() ? idempotencyKey.trim() : null)
            .userId(userId)
            .dealId(deal.getId())
            .contactEmail(req.contactEmail().trim().toLowerCase())
            .contactPhone(req.contactPhone().trim())
            .specialFareType(specialFare)
            .status(bookingStatus)
            .baseFare(baseFare)
            .taxesAndFees(taxes)
            .addonsTotal(addons)
            .seatFeesTotal(seatFees)
            .discountAmount(promoDiscount)
            .walletUsed(walletUsed)
            .totalAmount(total)
            .payableAmount(payable)
            .promoCode(req.promoCode() != null && !req.promoCode().isBlank() ? req.promoCode().trim().toUpperCase() : null)
            .extraBaggageKg(req.extraBaggageKg())
            .priorityBoarding(req.priorityBoarding())
            .delayInsurance(req.delayInsurance())
            .gstCompanyName(req.gstCompanyName())
            .gstNumber(req.gstNumber())
            .holdExpiresAt("PENDING_PAYMENT".equals(bookingStatus) ? Instant.now().plus(15, ChronoUnit.MINUTES) : null)
            .build();

        for (BookingDtos.PassengerInput pi : req.passengers()) {
            booking.getPassengers().add(Passenger.builder()
                .booking(booking)
                .fullName(pi.fullName().trim())
                .passengerType(pi.passengerType().toUpperCase())
                .age(pi.age())
                .seatCode(pi.seatCode() != null ? pi.seatCode().trim().toUpperCase() : null)
                .mealPreference(pi.mealPreference() != null ? pi.mealPreference().toUpperCase() : "NONE")
                .specialAssistance(pi.specialAssistance())
                .build());
        }
        booking = bookingRepository.save(booking);

        // Lock seats to BOOKED (or HELD if payment pending)
        for (Seat seat : assignedSeats) {
            seat.setStatus("CONFIRMED".equals(bookingStatus) ? "BOOKED" : "HELD");
            seat.setHeldByUserId(userId);
            seat.setHeldUntil("CONFIRMED".equals(bookingStatus) ? null : Instant.now().plus(15, ChronoUnit.MINUTES));
            seatRepository.save(seat);
            seatService.broadcastSeatEvent(deal.getId(), seat);
        }

        if ("CONFIRMED".equals(bookingStatus) && walletUsed.compareTo(BigDecimal.ZERO) > 0) {
            walletTxRepository.save(WalletTransaction.builder()
                .userId(userId).amount(walletUsed.negate()).txType("DEBIT")
                .referenceCode(pnr).description("Wallet credit applied to booking " + pnr).build());
        }

        paymentRepository.save(Payment.builder()
            .bookingId(booking.getId())
            .provider(paymentProvider.toUpperCase())
            .providerOrderId("ORD-" + pnr)
            .providerPaymentId("CONFIRMED".equals(bookingStatus) ? "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() : null)
            .amount(payable)
            .status("CONFIRMED".equals(bookingStatus) ? "CAPTURED" : "PENDING")
            .build());

        recommendationService.recordInteraction(userId,
            new RecommendationDtos.InteractionRequest(deal.getId(), deal.getArrivalCode(), "BOOK"));
        auditService.record(user.getEmail(), "CREATE_BOOKING", "Booking", pnr, null,
            deal.routeKey() + " ₹" + total + " [" + bookingStatus + "]");

        return toDto(booking);
    }

    public List<BookingDtos.BookingDto> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByBookedAtDesc(userId).stream().map(this::toDto).toList();
    }

    public Booking getAuthorizedBooking(String pnr, Long userId, boolean isAdmin) {
        Booking b = bookingRepository.findByPnrIgnoreCase(pnr.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + pnr));
        if (!isAdmin && !b.getUserId().equals(userId)) {
            throw new BusinessRuleException("FORBIDDEN", "You can only access your own bookings.");
        }
        return b;
    }

    @Transactional
    public BookingDtos.BookingDto cancelBooking(String pnr, Long userId, boolean isAdmin, String refundModeInput) {
        Booking b = getAuthorizedBooking(pnr, userId, isAdmin);
        if ("CANCELLED".equals(b.getStatus())) {
            throw new BusinessRuleException("ALREADY_CANCELLED", "This booking is already cancelled.");
        }
        FlightDeal deal = dealRepository.findById(b.getDealId())
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found."));

        int refundPct = computeRefundPct(deal.getCancellationPolicyCode(), deal.getDepartureTime());
        String refundMode = "WALLET".equalsIgnoreCase(refundModeInput) ? "WALLET" : "ORIGINAL_SOURCE";
        BigDecimal refund = b.getTotalAmount().multiply(BigDecimal.valueOf(refundPct))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if ("WALLET".equals(refundMode)) {
            refund = refund.multiply(new BigDecimal("1.05")).setScale(2, RoundingMode.HALF_UP);
        }

        b.setStatus("CANCELLED");
        b.setRefundAmount(refund);
        b.setRefundMode(refundMode);
        b.setCancelledAt(Instant.now());
        b.setUpdatedAt(Instant.now());
        bookingRepository.save(b);

        // Return seats to inventory
        int releasedSeats = 0;
        for (Passenger p : b.getPassengers()) {
            if ("INFANT".equalsIgnoreCase(p.getPassengerType())) continue;
            releasedSeats++;
            if (p.getSeatCode() != null) {
                seatService.releaseSeat(deal.getId(), p.getSeatCode(), b.getUserId(), true);
            }
        }
        deal.setAvailableSeats(Math.min(deal.getTotalSeats(), deal.getAvailableSeats() + releasedSeats));
        if (deal.getStatus() == DealStatus.SOLD_OUT && deal.getExpiryTime().isAfter(Instant.now())) {
            deal.setStatus(DealStatus.LIVE);
        }
        dealRepository.save(deal);

        if ("WALLET".equals(refundMode) && refund.compareTo(BigDecimal.ZERO) > 0) {
            User owner = userRepository.findById(b.getUserId()).orElseThrow();
            owner.setWalletBalance(owner.getWalletBalance().add(refund));
            userRepository.save(owner);
            walletTxRepository.save(WalletTransaction.builder()
                .userId(owner.getId()).amount(refund).txType("CREDIT")
                .referenceCode(b.getPnr()).description("Instant cancellation refund (+5% wallet bonus) for " + b.getPnr()).build());
        }
        return toDto(b);
    }

    @Transactional
    public BookingDtos.BookingDto claimDelayInsurance(String pnr, Long userId) {
        Booking b = getAuthorizedBooking(pnr, userId, false);
        if (!b.isDelayInsurance()) throw new BusinessRuleException("NO_INSURANCE", "Delay insurance was not selected on this booking.");
        if (!"DELAYED".equalsIgnoreCase(b.getFlightStatus())) throw new BusinessRuleException("NOT_DELAYED", "Instant payout applies when flight status is DELAYED.");
        if (b.isDelayClaimPaid()) throw new BusinessRuleException("ALREADY_CLAIMED", "Delay payout already credited.");

        BigDecimal payout = new BigDecimal("1500.00");
        User owner = userRepository.findById(userId).orElseThrow();
        owner.setWalletBalance(owner.getWalletBalance().add(payout));
        userRepository.save(owner);
        walletTxRepository.save(WalletTransaction.builder()
            .userId(userId).amount(payout).txType("INSURANCE_PAYOUT")
            .referenceCode(b.getPnr()).description("Instant delay protection payout for " + b.getPnr()).build());
        b.setDelayClaimPaid(true);
        return toDto(bookingRepository.save(b));
    }

    public BookingDtos.WalletSummaryDto getWallet(Long userId) {
        User u = userRepository.findById(userId).orElseThrow();
        return new BookingDtos.WalletSummaryDto(u.getWalletBalance(), u.getLoyaltyPoints(),
            u.getLoyaltyTier(), walletTxRepository.findByUserIdOrderByCreatedAtDesc(userId));
    }

    @Transactional
    public void sweepStalePendingBookings() {
        List<Booking> stale = bookingRepository.findByStatusAndHoldExpiresAtBefore("PENDING_PAYMENT", Instant.now());
        for (Booking b : stale) {
            b.setStatus("EXPIRED");
            b.setUpdatedAt(Instant.now());
            bookingRepository.save(b);
            FlightDeal deal = dealRepository.findById(b.getDealId()).orElse(null);
            if (deal != null) {
                int freed = (int) b.getPassengers().stream().filter(p -> !"INFANT".equalsIgnoreCase(p.getPassengerType())).count();
                deal.setAvailableSeats(Math.min(deal.getTotalSeats(), deal.getAvailableSeats() + freed));
                dealRepository.save(deal);
                for (Passenger p : b.getPassengers()) {
                    if (p.getSeatCode() != null) seatService.releaseSeat(deal.getId(), p.getSeatCode(), b.getUserId(), true);
                }
            }
        }
    }

    public BookingDtos.BookingDto toDto(Booking b) {
        DealDtos.DealDto dealDto = dealRepository.findById(b.getDealId())
            .map(d -> dealService.toDto(d, dealService.airlineMap(), dealService.airportMap(), dealService.destinationMap()))
            .orElse(null);
        List<BookingDtos.RefundSlabDto> timeline = dealDto != null
            ? buildRefundTimeline(dealDto.cancellationPolicyCode(), b.getTotalAmount()) : List.of();
        return new BookingDtos.BookingDto(
            b.getId(), b.getPnr(), b.getDealId(), b.getContactEmail(), b.getContactPhone(),
            b.getSpecialFareType(), b.getStatus(), b.getBaseFare(), b.getTaxesAndFees(),
            b.getAddonsTotal(), b.getSeatFeesTotal(), b.getDiscountAmount(), b.getWalletUsed(),
            b.getTotalAmount(), b.getPayableAmount(), b.getPromoCode(), b.getExtraBaggageKg(),
            b.isPriorityBoarding(), b.isDelayInsurance(), b.isDelayClaimPaid(), b.getFlightStatus(),
            b.getGstCompanyName(), b.getGstNumber(), b.getRefundAmount(), b.getRefundMode(),
            b.getBookedAt(), b.getCancelledAt(), b.getPassengers(), dealDto, timeline
        );
    }

    private int computeRefundPct(String policy, Instant departure) {
        long hours = Duration.between(Instant.now(), departure).toHours();
        return switch (policy != null ? policy.toUpperCase() : "FLEX_STD") {
            case "SAVER" -> hours >= 168 ? 70 : hours >= 24 ? 40 : 10;
            case "FLEX_PLUS" -> hours >= 24 ? 95 : 50;
            default -> hours >= 168 ? 90 : hours >= 24 ? 65 : 20;
        };
    }

    private List<BookingDtos.RefundSlabDto> buildRefundTimeline(String policy, BigDecimal total) {
        int p1 = "SAVER".equals(policy) ? 70 : "FLEX_PLUS".equals(policy) ? 95 : 90;
        int p2 = "SAVER".equals(policy) ? 40 : "FLEX_PLUS".equals(policy) ? 95 : 65;
        int p3 = "SAVER".equals(policy) ? 10 : "FLEX_PLUS".equals(policy) ? 50 : 20;
        return List.of(
            new BookingDtos.RefundSlabDto("7+ days before", p1, total.multiply(BigDecimal.valueOf(p1)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)),
            new BookingDtos.RefundSlabDto("24h – 7 days", p2, total.multiply(BigDecimal.valueOf(p2)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)),
            new BookingDtos.RefundSlabDto("< 24 hours", p3, total.multiply(BigDecimal.valueOf(p3)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP))
        );
    }

    private String generatePnr() {
        StringBuilder sb = new StringBuilder("FF-");
        for (int i = 0; i < 6; i++) sb.append(PNR_CHARS.charAt(random.nextInt(PNR_CHARS.length())));
        return sb.toString();
    }
}
