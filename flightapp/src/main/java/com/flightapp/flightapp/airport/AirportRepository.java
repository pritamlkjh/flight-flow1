package com.flightapp.flightapp.airport;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AirportRepository extends JpaRepository<Airport, String> {
    @Query(value = """
        SELECT * FROM airports
        WHERE (:q = '' OR
               lower(code) LIKE lower(concat(:q, '%')) OR
               lower(city) LIKE lower(concat('%', :q, '%')) OR
               lower(name) LIKE lower(concat('%', :q, '%')) OR
               lower(aliases) LIKE lower(concat('%', :q, '%')) OR
               similarity(lower(city || ' ' || aliases), lower(:q)) > 0.25)
        ORDER BY
          CASE WHEN lower(code) = lower(:q) THEN 0
               WHEN lower(city) LIKE lower(concat(:q, '%')) THEN 1
               ELSE 2 END,
          similarity(lower(city || ' ' || aliases), lower(:q)) DESC
        LIMIT 10
        """, nativeQuery = true)
    List<Airport> searchFuzzy(@Param("q") String query);
}
