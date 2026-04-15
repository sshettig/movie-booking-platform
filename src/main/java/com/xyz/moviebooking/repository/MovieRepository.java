package com.xyz.moviebooking.repository;

import com.xyz.moviebooking.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MovieRepository extends JpaRepository<Movie, UUID> {
    List<Movie> findByIsActive(Boolean isActive);

    @Query("SELECT DISTINCT m FROM Movie m " +
            "JOIN Show s ON s.movieId = m.id " +
            "JOIN Screen sc ON sc.id = s.screenId " +
            "JOIN Theatre t ON t.id = sc.theatreId " +
            "WHERE t.city = :city AND m.isActive = true")
    List<Movie> findMoviesByCity(@Param("city") String city);

    List<Movie> findByLanguageAndIsActive(String language, Boolean isActive);

    List<Movie> findByGenreAndIsActive(String genre, Boolean isActive);
}
