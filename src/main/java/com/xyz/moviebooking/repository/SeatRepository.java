package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SeatRepository extends JpaRepository<Seat, UUID> {
    List<Seat> findByShowId(UUID showId);

    List<Seat> findByShowIdAndStatus(UUID showId, Seat.SeatStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.id IN :seatIds")
    List<Seat> findByIdInWithLock(@Param("seatIds") List<UUID> seatIds);

    @Query("SELECT COUNT(s) FROM Seat s WHERE s.showId = :showId AND s.status = :status")
    long countByShowIdAndStatus(@Param("showId") UUID showId, @Param("status") Seat.SeatStatus status);

    @Modifying
    @Query("UPDATE Seat s SET s.status = :newStatus WHERE s.showId = :showId AND s.id IN :seatIds")
    int updateSeatStatus(
            @Param("showId") UUID showId,
            @Param("seatIds") List<UUID> seatIds,
            @Param("newStatus") Seat.SeatStatus newStatus);
}
