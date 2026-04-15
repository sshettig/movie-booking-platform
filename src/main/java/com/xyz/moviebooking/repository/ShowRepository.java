package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ShowRepository extends JpaRepository<Show, UUID> {
    List<Show> findByMovieIdAndShowDate(UUID movieId, LocalDate showDate);

    List<Show> findByScreenIdAndShowDate(UUID screenId, LocalDate showDate);

    @Query("SELECT s FROM Show s WHERE s.screenId = :screenId " +
            "AND s.showDate = :showDate " +
            "AND s.status != 'CANCELLED' " +
            "AND ((s.showTime < :endTime AND s.endTime > :startTime))")
    List<Show> findOverlappingShows(
            @Param("screenId") UUID screenId,
            @Param("showDate") LocalDate showDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);

    @Query("SELECT s FROM Show s " +
            "JOIN Screen sc ON sc.id = s.screenId " +
            "WHERE sc.theatreId = :theatreId AND s.movieId = :movieId " +
            "AND s.showDate = :showDate AND s.status = 'SCHEDULED'")
    List<Show> findShowsByTheatreAndMovie(
            @Param("theatreId") UUID theatreId,
            @Param("movieId") UUID movieId,
            @Param("showDate") LocalDate showDate);
}
