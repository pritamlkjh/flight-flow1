package com.flightapp.flightapp.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);
    Optional<Booking> findByPnrIgnoreCase(String pnr);
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);
    List<Booking> findByStatusAndHoldExpiresAtBefore(String status, Instant now);
    List<Booking> findTop100ByOrderByBookedAtDesc();
    boolean existsByUserIdAndDealIdAndStatus(Long userId, Long dealId, String status);
}
