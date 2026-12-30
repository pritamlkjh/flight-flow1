package com.flightapp.flightapp.recommendation;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserInteractionRepository extends JpaRepository<UserInteraction, Long> {
    List<UserInteraction> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);
    List<UserInteraction> findTop200ByOrderByCreatedAtDesc();
}
