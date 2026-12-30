package com.flightapp.flightapp.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SavedTravelerRepository extends JpaRepository<SavedTraveler, Long> {
    List<SavedTraveler> findByUserIdOrderByCreatedAtDesc(Long userId);
}
