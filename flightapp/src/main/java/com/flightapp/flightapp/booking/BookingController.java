package com.flightapp.flightapp.booking;

import com.flightapp.flightapp.auth.Role;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.promo.PromoCode;
import com.flightapp.flightapp.promo.PromoService;
import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;
    private final TicketPdfService ticketPdfService;
    private final FlightDealRepository dealRepository;
    private final PromoService promoService;

    @PostMapping("/bookings/verify-fare")
    public BookingDtos.VerifyFareResponse verifyFare(@Valid @RequestBody BookingDtos.VerifyFareRequest req) {
        return bookingService.verifyFare(req);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingDtos.BookingDto create(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        @Valid @RequestBody BookingDtos.BookingRequest req
    ) {
        return bookingService.createBooking(principal.id(), req, idempotencyKey);
    }

    @GetMapping("/bookings/me")
    public List<BookingDtos.BookingDto> myBookings(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.getMyBookings(principal.id());
    }

    @GetMapping("/bookings/{pnr}")
    public BookingDtos.BookingDto getByPnr(
        @PathVariable String pnr,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Booking b = bookingService.getAuthorizedBooking(pnr, principal.id(), principal.role() == Role.ADMIN);
        return bookingService.toDto(b);
    }

    @PostMapping("/bookings/{pnr}/cancel")
    public BookingDtos.BookingDto cancel(
        @PathVariable String pnr,
        @RequestBody(required = false) BookingDtos.CancelRequest req,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return bookingService.cancelBooking(pnr, principal.id(), principal.role() == Role.ADMIN,
            req != null ? req.refundMode() : "ORIGINAL_SOURCE");
    }

    @PostMapping("/bookings/{pnr}/claim-delay")
    public BookingDtos.BookingDto claimDelay(
        @PathVariable String pnr,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return bookingService.claimDelayInsurance(pnr, principal.id());
    }

    @GetMapping("/bookings/{pnr}/ticket.pdf")
    public ResponseEntity<byte[]> ticketPdf(
        @PathVariable String pnr,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Booking b = bookingService.getAuthorizedBooking(pnr, principal.id(), principal.role() == Role.ADMIN);
        FlightDeal d = dealRepository.findById(b.getDealId()).orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        byte[] pdf = ticketPdfService.generateTicketPdf(b, d);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=FlightFlow-" + b.getPnr() + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @GetMapping("/bookings/{pnr}/calendar.ics")
    public ResponseEntity<byte[]> calendarIcs(
        @PathVariable String pnr,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        Booking b = bookingService.getAuthorizedBooking(pnr, principal.id(), principal.role() == Role.ADMIN);
        FlightDeal d = dealRepository.findById(b.getDealId()).orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
        String ics = ticketPdfService.generateIcs(b, d);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=FlightFlow-" + b.getPnr() + ".ics")
            .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
            .body(ics.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/wallet")
    public BookingDtos.WalletSummaryDto wallet(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.getWallet(principal.id());
    }

    @GetMapping("/promos")
    public List<PromoCode> activePromos() {
        return promoService.listActive();
    }

    @PostMapping("/payments/webhook")
    public Map<String, String> paymentWebhook(@RequestBody Map<String, Object> payload) {
        // Placeholder endpoint for Razorpay/Stripe signed webhook verification in live gateway mode
        return Map.of("status", "received");
    }
}
