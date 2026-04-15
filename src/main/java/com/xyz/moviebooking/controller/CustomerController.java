package com.xyz.moviebooking.controller;

import com.xyz.moviebooking.dto.request.BookTicketsRequest;
import com.xyz.moviebooking.dto.response.BookingResponse;
import com.xyz.moviebooking.dto.response.PriceCalculationResponse;
import com.xyz.moviebooking.dto.response.ShowDetailsResponse;
import com.xyz.moviebooking.model.Movie;
import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;
import com.xyz.moviebooking.repository.MovieRepository;
import com.xyz.moviebooking.repository.SeatRepository;
import com.xyz.moviebooking.repository.ShowRepository;
import com.xyz.moviebooking.service.BookingService;
import com.xyz.moviebooking.service.OfferService;
import com.xyz.moviebooking.service.ShowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST API for customer operations
 */
@RestController
@RequestMapping("/api/v1/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final MovieRepository movieRepository;
    private final ShowService showService;
    private final BookingService bookingService;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final OfferService offerService;

    /**
     * Browse movies (filter by city, language, genre)
     * GET /api/v1/customer/movies?city=Mumbai&language=Hindi&genre=Action
     */
    @GetMapping("/movies")
    public ResponseEntity<List<Movie>> browseMovies(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String genre) {

        List<Movie> movies;

        if (city != null && !city.isEmpty()) {
            movies = movieRepository.findMoviesByCity(city);
        } else if (language != null && !language.isEmpty()) {
            movies = movieRepository.findByLanguageAndIsActive(language, true);
        } else if (genre != null && !genre.isEmpty()) {
            movies = movieRepository.findByGenreAndIsActive(genre, true);
        } else {
            movies = movieRepository.findByIsActive(true);
        }

        return ResponseEntity.ok(movies);
    }

    /**
     * Get theatres showing a movie with show timings (Read Scenario 1)
     * GET /api/v1/customer/movies/{movieId}/shows?city=Mumbai&date=2024-02-01
     */
    @GetMapping("/movies/{movieId}/shows")
    public ResponseEntity<List<ShowDetailsResponse>> getShowsForMovie(
            @PathVariable UUID movieId,
            @RequestParam String city,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<ShowDetailsResponse> shows = showService.getShowsForMovie(movieId, city, date);
        return ResponseEntity.ok(shows);
    }

    /**
     * Get available seats for a show
     * GET /api/v1/customer/shows/{showId}/seats
     */
    @GetMapping("/shows/{showId}/seats")
    public ResponseEntity<List<Seat>> getAvailableSeats(@PathVariable UUID showId) {
        List<Seat> seats = seatRepository.findByShowIdAndStatus(showId, Seat.SeatStatus.AVAILABLE);
        return ResponseEntity.ok(seats);
    }

    /**
     * Calculate price with offers (Read Scenario 2)
     * POST /api/v1/customer/offers/calculate
     */
    @PostMapping("/offers/calculate")
    public ResponseEntity<PriceCalculationResponse> calculateOffers(
            @RequestParam UUID showId,
            @RequestParam List<UUID> seatIds) {

        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new RuntimeException("Show not found"));

        List<Seat> seats = seatRepository.findAllById(seatIds);

        PriceCalculationResponse pricing = offerService.calculatePrice(show, seats);
        return ResponseEntity.ok(pricing);
    }

    /**
     * Book tickets (Write Scenario 1)
     * POST /api/v1/customer/bookings
     */
    @PostMapping("/bookings")
    public ResponseEntity<BookingResponse> bookTickets(
            @RequestParam UUID customerId, // In real app, extract from JWT token
            @Valid @RequestBody BookTicketsRequest request) {

        BookingResponse booking = bookingService.bookTickets(customerId, request);
        return ResponseEntity.ok(booking);
    }

    /**
     * Get booking details
     * GET /api/v1/customer/bookings/{bookingId}
     */
    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<BookingResponse> getBooking(@PathVariable UUID bookingId) {
        BookingResponse booking = bookingService.getBooking(bookingId);
        return ResponseEntity.ok(booking);
    }

    /**
     * Cancel booking
     * DELETE /api/v1/customer/bookings/{bookingId}
     */
    @DeleteMapping("/bookings/{bookingId}")
    public ResponseEntity<Void> cancelBooking(
            @PathVariable UUID bookingId,
            @RequestParam UUID customerId) { // In real app, extract from JWT token

        bookingService.cancelBooking(bookingId, customerId);
        return ResponseEntity.noContent().build();
    }
}
