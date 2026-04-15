package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TheatreRepository extends JpaRepository<Theatre, UUID> {
    List<Theatre> findByCityAndIsActive(String city, Boolean isActive);

    List<Theatre> findByPartnerId(UUID partnerId);

    @Query("SELECT DISTINCT t FROM Theatre t " +
            "JOIN Screen sc ON sc.theatreId = t.id " +
            "JOIN Show s ON s.screenId = sc.id " +
            "WHERE s.movieId = :movieId AND t.city = :city AND t.isActive = true")
    List<Theatre> findTheatresShowingMovie(@Param("movieId") UUID movieId, @Param("city") String city);
}
