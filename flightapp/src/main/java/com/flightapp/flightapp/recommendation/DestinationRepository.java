package com.flightapp.flightapp.recommendation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DestinationRepository extends JpaRepository<Destination, Long> {
    Optional<Destination> findByAirportCodeIgnoreCase(String airportCode);
}
