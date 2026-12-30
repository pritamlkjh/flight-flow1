package com.flightapp.flightapp.deal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.Instant;
import java.util.List;

public interface FlightDealRepository extends JpaRepository<FlightDeal, Long>, JpaSpecificationExecutor<FlightDeal> {
    List<FlightDeal> findByDeletedFalseAndStatusAndExpiryTimeAfter(DealStatus status, Instant now);
    List<FlightDeal> findByDeletedFalseOrderByCreatedAtDesc();
    List<FlightDeal> findByStatusAndPublishAtLessThanEqualAndDeletedFalse(DealStatus status, Instant now);
    List<FlightDeal> findByStatusAndExpiryTimeBeforeAndDeletedFalse(DealStatus status, Instant now);
    List<FlightDeal> findByArrivalCodeIgnoreCaseAndDeletedFalseAndStatusAndExpiryTimeAfter(String arrivalCode, DealStatus status, Instant now);
}
