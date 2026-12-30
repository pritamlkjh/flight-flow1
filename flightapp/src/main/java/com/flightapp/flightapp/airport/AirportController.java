package com.flightapp.flightapp.airport;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AirportController {
    private final AirportRepository airportRepository;
    private final AirlineRepository airlineRepository;

    @GetMapping("/airports")
    public List<Airport> searchAirports(@RequestParam(name = "q", defaultValue = "") String q) {
        String trimmed = q.trim();
        return trimmed.isEmpty() ? airportRepository.findAll() : airportRepository.searchFuzzy(trimmed);
    }

    @GetMapping("/airlines")
    public List<Airline> listAirlines() {
        return airlineRepository.findAll();
    }
}
