package com.flightapp.flightapp.deal;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DealPriceHistoryRepository extends JpaRepository<DealPriceHistory, Long> {
    List<DealPriceHistory> findByRouteKeyOrderByRecordedAtAsc(String routeKey);
    List<DealPriceHistory> findByDealIdOrderByRecordedAtAsc(Long dealId);
}
