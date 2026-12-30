package com.flightapp.flightapp.seat;

import com.flightapp.flightapp.common.ConflictException;
import com.flightapp.flightapp.common.ResourceNotFoundException;
import com.flightapp.flightapp.deal.FlightDeal;
import com.flightapp.flightapp.deal.FlightDealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeatService {
    private final SeatRepository seatRepository;
    private final FlightDealRepository dealRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${app.booking.seat-hold-minutes:10}")
    private int holdMinutes;

    @Transactional
    public List<Seat> getOrCreateSeats(Long dealId) {
        FlightDeal deal = dealRepository.findById(dealId)
            .orElseThrow(() -> new ResourceNotFoundException("Deal not found: #" + dealId));
        List<Seat> existing = seatRepository.findByDealIdOrderByRowNumAscColLetterAsc(dealId);
        if (!existing.isEmpty()) {
            // Release any expired holds lazily for immediate accuracy
            Instant now = Instant.now();
            boolean changed = false;
            for (Seat s : existing) {
                if ("HELD".equals(s.getStatus()) && s.getHeldUntil() != null && s.getHeldUntil().isBefore(now)) {
                    s.setStatus("AVAILABLE");
                    s.setHeldByUserId(null);
                    s.setHeldUntil(null);
                    changed = true;
                }
            }
            if (changed) seatRepository.saveAll(existing);
            return existing;
        }

        // Generate realistic aircraft cabin layout (3-3 for A320neo/737 MAX, 2-2 for smaller Business deals)
        String[] cols = deal.getTotalSeats() <= 16 ? new String[]{"A", "B", "E", "F"} : new String[]{"A", "B", "C", "D", "E", "F"};
        int rows = (int) Math.ceil((double) deal.getTotalSeats() / cols.length);
        int preBooked = Math.max(0, deal.getTotalSeats() - deal.getAvailableSeats());
        List<Seat> created = new ArrayList<>();
        int count = 0;

        for (int r = 1; r <= rows && count < deal.getTotalSeats(); r++) {
            boolean exitRow = (r == 3 && rows >= 5);
            boolean overWing = (r >= Math.max(2, rows / 2) && r <= Math.min(rows, rows / 2 + 1));
            for (String col : cols) {
                if (count >= deal.getTotalSeats()) break;
                String seatType = (col.equals("A") || col.equals("F")) ? "WINDOW"
                    : ((cols.length == 4) || col.equals("C") || col.equals("D")) ? "AISLE" : "MIDDLE";
                BigDecimal fee = exitRow ? new BigDecimal("500.00")
                    : r == 1 ? new BigDecimal("400.00")
                    : seatType.equals("WINDOW") ? new BigDecimal("250.00")
                    : seatType.equals("AISLE") ? new BigDecimal("150.00")
                    : BigDecimal.ZERO;

                created.add(Seat.builder()
                    .dealId(dealId)
                    .seatCode(r + col)
                    .rowNum(r)
                    .colLetter(col)
                    .seatType(seatType)
                    .extraFee(fee)
                    .exitRow(exitRow)
                    .overWing(overWing)
                    .powerOutlet(r <= 3)
                    .status(count < preBooked ? "BOOKED" : "AVAILABLE")
                    .build());
                count++;
            }
        }
        return seatRepository.saveAll(created);
    }

    @Transactional
    public Seat holdSeat(Long dealId, String seatCode, Long userId) {
        getOrCreateSeats(dealId);
        Seat seat = seatRepository.findByDealIdAndSeatCode(dealId, seatCode.toUpperCase())
            .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatCode));
        Instant now = Instant.now();
        if ("BOOKED".equals(seat.getStatus())) {
            throw new ConflictException("SEAT_BOOKED", "Seat " + seatCode + " is already booked.");
        }
        if ("HELD".equals(seat.getStatus()) && seat.getHeldUntil() != null && seat.getHeldUntil().isAfter(now)
            && !userId.equals(seat.getHeldByUserId())) {
            throw new ConflictException("SEAT_HELD", "Seat " + seatCode + " is temporarily held by another traveler.");
        }
        seat.setStatus("HELD");
        seat.setHeldByUserId(userId);
        seat.setHeldUntil(now.plus(holdMinutes, ChronoUnit.MINUTES));
        seat = seatRepository.save(seat);
        broadcastSeatEvent(dealId, seat);
        return seat;
    }

    @Transactional
    public Seat releaseSeat(Long dealId, String seatCode, Long userId, boolean force) {
        Seat seat = seatRepository.findByDealIdAndSeatCode(dealId, seatCode.toUpperCase())
            .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatCode));
        if ("BOOKED".equals(seat.getStatus()) && !force) return seat;
        if ("HELD".equals(seat.getStatus()) && !force && !userId.equals(seat.getHeldByUserId())) {
            throw new ConflictException("NOT_HOLDER", "Cannot release a seat held by another traveler.");
        }
        seat.setStatus("AVAILABLE");
        seat.setHeldByUserId(null);
        seat.setHeldUntil(null);
        seat = seatRepository.save(seat);
        broadcastSeatEvent(dealId, seat);
        return seat;
    }

    @Transactional
    public void releaseExpiredHolds() {
        List<Seat> expired = seatRepository.findByStatusAndHeldUntilBefore("HELD", Instant.now());
        for (Seat s : expired) {
            s.setStatus("AVAILABLE");
            s.setHeldByUserId(null);
            s.setHeldUntil(null);
            seatRepository.save(s);
            broadcastSeatEvent(s.getDealId(), s);
        }
    }

    public void broadcastSeatEvent(Long dealId, Seat seat) {
        try {
            messagingTemplate.convertAndSend("/topic/deals/" + dealId + "/seats",
                new SeatUpdateEvent(dealId, seat.getSeatCode(), seat.getStatus(), seat.getHeldByUserId(), seat.getHeldUntil()));
        } catch (Exception ignored) {
            // Non-fatal if no subscribers connected
        }
    }

    public record SeatUpdateEvent(Long dealId, String seatCode, String status, Long heldByUserId, Instant heldUntil) {}
}
