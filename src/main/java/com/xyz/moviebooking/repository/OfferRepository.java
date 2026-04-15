package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Offer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OfferRepository extends JpaRepository<Offer, UUID> {
    Optional<Offer> findByCode(String code);

    @Query("SELECT o FROM Offer o WHERE o.isActive = true " +
            "AND o.validFrom <= :currentTime " +
            "AND o.validUntil >= :currentTime")
    List<Offer> findActiveOffers(@Param("currentTime") LocalDateTime currentTime);
}
