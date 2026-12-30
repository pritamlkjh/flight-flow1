package com.flightapp.flightapp.seat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByDealIdOrderByRowNumAscColLetterAsc(Long dealId);
    Optional<Seat> findByDealIdAndSeatCode(Long dealId, String seatCode);
    List<Seat> findByStatusAndHeldUntilBefore(String status, Instant now);
}
