package com.flightapp.flightapp.itinerary;

import com.flightapp.flightapp.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/itineraries")
@RequiredArgsConstructor
public class ItineraryController {
    private final ItineraryService itineraryService;

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public Itinerary generate(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ItineraryDtos.GenerateRequest req
    ) {
        return itineraryService.generate(principal.id(), req);
    }

    @GetMapping("/me")
    public List<Itinerary> myItineraries(@AuthenticationPrincipal UserPrincipal principal) {
        return itineraryService.listMine(principal.id());
    }

    @GetMapping("/{id}")
    public Itinerary getOne(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return itineraryService.getAuthorized(id, principal.id());
    }

    @PutMapping("/{id}")
    public Itinerary update(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ItineraryDtos.UpdateItineraryRequest req
    ) {
        return itineraryService.update(id, principal.id(), req);
    }

    @PutMapping("/{id}/items/reorder")
    public Itinerary reorder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ItineraryDtos.ReorderRequest req
    ) {
        return itineraryService.reorderItems(id, principal.id(), req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        itineraryService.delete(id, principal.id());
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        Itinerary it = itineraryService.getAuthorized(id, principal.id());
        byte[] pdf = itineraryService.exportPdf(it);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=FlightFlow-Itinerary-" + it.getDestinationCode() + ".pdf")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdf);
    }

    @GetMapping("/{id}/calendar.ics")
    public ResponseEntity<byte[]> exportIcs(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        Itinerary it = itineraryService.getAuthorized(id, principal.id());
        String ics = itineraryService.exportIcs(it);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=FlightFlow-Itinerary-" + it.getDestinationCode() + ".ics")
            .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
            .body(ics.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/shared/{shareToken}")
    public Itinerary getShared(@PathVariable String shareToken) {
        return itineraryService.getShared(shareToken);
    }

    @PostMapping("/shared/{shareToken}/vote")
    public Itinerary vote(@PathVariable String shareToken, @Valid @RequestBody ItineraryDtos.VoteRequest req) {
        return itineraryService.upvoteSharedItem(shareToken, req.itemId());
    }
}
