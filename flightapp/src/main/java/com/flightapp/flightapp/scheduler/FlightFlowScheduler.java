package com.flightapp.flightapp.scheduler;

import com.flightapp.flightapp.admin.FeatureFlagRepository;
import com.flightapp.flightapp.booking.BookingService;
import com.flightapp.flightapp.deal.DealService;
import com.flightapp.flightapp.deal.DealStatus;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import com.flightapp.flightapp.engagement.EngagementService;
import com.flightapp.flightapp.seat.SeatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class FlightFlowScheduler {
    private final SeatService seatService;
    private final BookingService bookingService;
    private final FlightDealRepository dealRepository;
    private final DealService dealService;
    private final FeatureFlagRepository featureFlagRepository;
    private final EngagementService engagementService;

    @Scheduled(fixedDelay = 60_000)
    public void maintainInventory() {
        seatService.releaseExpiredHolds();
        bookingService.sweepStalePendingBookings();
        syncDealLifecycle();
        engagementService.checkPriceAlerts();
    }

    @Transactional
    public void syncDealLifecycle() {
        Instant now = Instant.now();
        List<FlightDeal> toPublish = dealRepository.findByStatusAndPublishAtLessThanEqualAndDeletedFalse(DealStatus.SCHEDULED, now);
        for (FlightDeal d : toPublish) {
            d.setStatus(DealStatus.LIVE);
            d.setUpdatedAt(now);
            dealRepository.save(d);
        }
        List<FlightDeal> toExpire = dealRepository.findByStatusAndExpiryTimeBeforeAndDeletedFalse(DealStatus.LIVE, now);
        for (FlightDeal d : toExpire) {
            d.setStatus(DealStatus.EXPIRED);
            d.setUpdatedAt(now);
            dealRepository.save(d);
        }
    }

    @Scheduled(fixedDelay = 300_000)
    @Transactional
    public void runDynamicPricing() {
        boolean enabled = featureFlagRepository.findById("dynamic_pricing")
            .map(f -> f.isEnabled()).orElse(false);
        if (!enabled) return;

        List<FlightDeal> live = dealRepository.findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus.LIVE, Instant.now());
        for (FlightDeal d : live) {
            if (!d.isDynamicPricingEnabled() || d.getMinDynamicPrice() == null || d.getMaxDynamicPrice() == null) continue;
            double bookedRatio = d.getTotalSeats() > 0 ? (double) (d.getTotalSeats() - d.getAvailableSeats()) / d.getTotalSeats() : 0.0;
            // Adjust fare smoothly only when occupancy crosses high/low bands
            BigDecimal target = bookedRatio >= 0.75
                ? d.getPrice().multiply(new BigDecimal("1.04"))
                : bookedRatio <= 0.25 ? d.getPrice().multiply(new BigDecimal("0.98")) : d.getPrice();
            target = target.setScale(0, RoundingMode.HALF_UP)
                .max(d.getMinDynamicPrice()).min(d.getMaxDynamicPrice());
            if (target.compareTo(d.getPrice()) != 0) {
                d.setPrice(target);
                d.setUpdatedAt(Instant.now());
                dealRepository.save(d);
                dealService.recordPrice(d, "DYNAMIC_PRICING");
            }
        }
    }
}
