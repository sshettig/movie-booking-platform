package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByBookingReference(String bookingReference);

    List<Booking> findByCustomerId(UUID customerId);

    List<Booking> findByShowId(UUID showId);
}
