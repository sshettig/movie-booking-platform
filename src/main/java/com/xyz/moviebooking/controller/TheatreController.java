package com.xyz.moviebooking.controller;

import com.xyz.moviebooking.dto.request.CreateShowRequest;
import com.xyz.moviebooking.model.Booking;
import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;
import com.xyz.moviebooking.repository.BookingRepository;
import com.xyz.moviebooking.repository.SeatRepository;
import com.xyz.moviebooking.service.ShowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API for theatre partner operations
 */
@RestController
@RequestMapping("/api/v1/theatre")
@RequiredArgsConstructor
public class TheatreController {

    private final ShowService showService;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;

    /**
     * Create new show (Write Scenario 2)
     * POST /api/v1/theatre/shows
     */
    @PostMapping("/shows")
    public ResponseEntity<Show> createShow(
            @RequestParam UUID partnerId, // In real app, extract from JWT token
            @Valid @RequestBody CreateShowRequest request) {

        Show show = showService.createShow(partnerId, request);
        return ResponseEntity.ok(show);
    }

    /**
     * Update show details (Write Scenario 2)
     * PUT /api/v1/theatre/shows/{showId}
     */
    @PutMapping("/shows/{showId}")
    public ResponseEntity<Show> updateShow(
            @PathVariable UUID showId,
            @RequestParam UUID partnerId,
            @Valid @RequestBody CreateShowRequest request) {

        Show show = showService.updateShow(showId, partnerId, request);
        return ResponseEntity.ok(show);
    }

    /**
     * Delete show (Write Scenario 2)
     * DELETE /api/v1/theatre/shows/{showId}
     */
    @DeleteMapping("/shows/{showId}")
    public ResponseEntity<Void> deleteShow(
            @PathVariable UUID showId,
            @RequestParam UUID partnerId) {

        showService.deleteShow(showId, partnerId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Update seat inventory (Write Scenario 3)
     * PUT /api/v1/theatre/shows/{showId}/seats
     */
    @PutMapping("/shows/{showId}/seats")
    public ResponseEntity<String> updateSeatInventory(
            @PathVariable UUID showId,
            @RequestParam List<UUID> seatIds,
            @RequestParam Seat.SeatStatus status) {

        int updated = seatRepository.updateSeatStatus(showId, seatIds, status);
        return ResponseEntity.ok("Updated " + updated + " seats");
    }

    /**
     * Get all bookings for theatre shows
     * GET /api/v1/theatre/shows/{showId}/bookings
     */
    @GetMapping("/shows/{showId}/bookings")
    public ResponseEntity<List<Booking>> getShowBookings(@PathVariable UUID showId) {
        List<Booking> bookings = bookingRepository.findByShowId(showId);
        return ResponseEntity.ok(bookings);
    }

    /**
     * Get seats for a show
     * GET /api/v1/theatre/shows/{showId}/seats
     */
    @GetMapping("/shows/{showId}/seats")
    public ResponseEntity<List<Seat>> getShowSeats(@PathVariable UUID showId) {
        List<Seat> seats = seatRepository.findByShowId(showId);
        return ResponseEntity.ok(seats);
    }
}
