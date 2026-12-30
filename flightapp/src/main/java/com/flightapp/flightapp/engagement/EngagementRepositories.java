package com.flightapp.flightapp.engagement;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {
    List<WatchlistItem> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<WatchlistItem> findByUserIdAndDealId(Long userId, Long dealId);
}

interface PriceAlertRepository extends JpaRepository<PriceAlert, Long> {
    List<PriceAlert> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<PriceAlert> findByActiveTrue();
}

interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrderByCreatedAtDesc(Long userId);
}

interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByRouteKeyOrderByCreatedAtDesc(String routeKey);
}

interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {
    List<SupportTicket> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<SupportTicket> findAllByOrderByCreatedAtDesc();
}
