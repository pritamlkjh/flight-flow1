package com.flightapp.flightapp.config;

import com.flightapp.flightapp.ai.EmbeddingService;
import com.flightapp.flightapp.auth.*;
import com.flightapp.flightapp.booking.BookingRepository;
import com.flightapp.flightapp.booking.BookingService;
import com.flightapp.flightapp.booking.BookingDtos;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.itinerary.ItineraryDtos;
import com.flightapp.flightapp.itinerary.ItineraryRepository;
import com.flightapp.flightapp.itinerary.ItineraryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmbeddingService embeddingService;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final FlightDealRepository dealRepository;
    private final ItineraryRepository itineraryRepository;
    private final ItineraryService itineraryService;
    private final com.flightapp.flightapp.seat.SeatService seatService;

    @Value("${app.admin.seed-email:admin@flightflow.in}")
    private String adminEmail;

    @Value("${app.admin.seed-password:Admin@Flow2026}")
    private String adminPassword;

    @Value("${app.admin.seed-name:FlightFlow Admin}")
    private String adminName;

    @Value("${app.demo.enabled:false}")
    private boolean demoEnabled;

    @Override
    public void run(String... args) {
        // 1. Always populate missing pgvector embeddings for destinations and policy chunks
        try {
            embeddingService.populateMissingEmbeddings();
        } catch (Exception ex) {
            log.warn("Could not populate pgvector embeddings yet: {}", ex.getMessage());
        }

        // 2. Seed primary Admin from env variables
        ensureUser(adminEmail, adminName, "+919000000001", adminPassword, Role.ADMIN, new BigDecimal("5000.00"), 1500, false);

        // 3. Seed demo sandbox accounts when enabled
        if (demoEnabled) {
            User demoUser = ensureUser("demo-user@flightflow.in", "Aarav Sen (Demo)", "+919876543210",
                "DemoUser@2026", Role.USER, new BigDecimal("4500.00"), 850, true);
            ensureUser("demo-admin@flightflow.in", "Maya Roy (Demo Admin)", "+919876500000",
                "DemoAdmin@2026", Role.ADMIN, new BigDecimal("10000.00"), 2400, true);

            // Seed one sample booking & flight-aware itinerary for the demo user so recruiters see live UX instantly
            if (bookingRepository.findByUserIdOrderByBookedAtDesc(demoUser.getId()).isEmpty()) {
                dealRepository.findAll().stream()
                    .filter(d -> d.getArrivalCode().equals("GOI") && d.getAvailableSeats() >= 2)
                    .findFirst()
                    .ifPresent(deal -> {
                        try {
                            String freeSeat = seatService.getOrCreateSeats(deal.getId()).stream()
                                .filter(s -> "AVAILABLE".equals(s.getStatus()))
                                .map(com.flightapp.flightapp.seat.Seat::getSeatCode)
                                .findFirst().orElse(null);
                            var booking = bookingService.createBooking(demoUser.getId(),
                                new BookingDtos.BookingRequest(
                                    deal.getId(), demoUser.getEmail(), "+919876543210", "REGULAR",
                                    List.of(new BookingDtos.PassengerInput("Aarav Sen", "ADULT", 22, freeSeat, "VEG", null)),
                                    0, false, true, null, null, false, null, null, deal.getPrice(), "SUCCESS"
                                ), "SEED-DEMO-GOI-1");
                            if (itineraryRepository.findByUserIdOrderByUpdatedAtDesc(demoUser.getId()).isEmpty()) {
                                itineraryService.generate(demoUser.getId(), new ItineraryDtos.GenerateRequest(
                                    booking.id(), deal.getId(), "GOI", 3, 2, new BigDecimal("18000"),
                                    "BALANCED", "FRIENDS", List.of("BEACH", "FOOD", "HERITAGE"), null
                                ));
                            }
                        } catch (Exception ex) {
                            log.warn("Sample demo booking skipped: {}", ex.getMessage());
                        }
                    });
            }
        }
    }

    private User ensureUser(String email, String name, String phone, String rawPassword, Role role,
                            BigDecimal wallet, int points, boolean isDemo) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = userRepository.save(User.builder()
                .fullName(name)
                .email(email.toLowerCase())
                .phone(phone)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(role)
                .walletBalance(wallet)
                .loyaltyPoints(points)
                .demoAccount(isDemo)
                .build());
            preferenceRepository.save(UserPreference.builder()
                .userId(u.getId())
                .homeAirportCode("CCU")
                .preferredVibes("beaches,hills,heritage,food")
                .onboardingCompleted(isDemo)
                .build());
            return u;
        });
    }
}
