package com.flightapp.flightapp.seat;

import com.flightapp.flightapp.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/deals/{dealId}/seats")
@RequiredArgsConstructor
public class SeatController {
    private final SeatService seatService;

    @GetMapping
    public List<Seat> getSeats(@PathVariable Long dealId) {
        return seatService.getOrCreateSeats(dealId);
    }

    @PostMapping("/{seatCode}/hold")
    public Seat holdSeat(
        @PathVariable Long dealId,
        @PathVariable String seatCode,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return seatService.holdSeat(dealId, seatCode, principal.id());
    }

    @DeleteMapping("/{seatCode}/hold")
    public Seat releaseSeat(
        @PathVariable Long dealId,
        @PathVariable String seatCode,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return seatService.releaseSeat(dealId, seatCode, principal.id(), false);
    }
}
