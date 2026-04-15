package com.xyz.moviebooking.service;

import com.xyz.moviebooking.dto.request.CreateShowRequest;
import com.xyz.moviebooking.dto.response.ShowDetailsResponse;
import com.xyz.moviebooking.exception.InvalidOperationException;
import com.xyz.moviebooking.exception.ResourceNotFoundException;
import com.xyz.moviebooking.model.*;
import com.xyz.moviebooking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing shows (Theatre partner operations)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ShowService {

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;
    private final TheatreRepository theatreRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;

    /**
     * Create a new show (Theatre partner operation)
     */
    @Transactional
    public Show createShow(UUID partnerId, CreateShowRequest request) {
        log.info("Creating show for movie: {}, screen: {}", request.getMovieId(), request.getScreenId());

        // Validate movie exists
        Movie movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));

        // Validate screen exists and belongs to partner
        Screen screen = screenRepository.findById(request.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found"));

        Theatre theatre = theatreRepository.findById(screen.getTheatreId())
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));

        if (!theatre.getPartnerId().equals(partnerId)) {
            throw new InvalidOperationException("Screen does not belong to your theatre");
        }

        // Calculate end time
        LocalTime endTime = request.getShowTime().plusMinutes(movie.getDurationMinutes() + 30); // 30 min buffer

        // Check for overlapping shows
        List<Show> overlapping = showRepository.findOverlappingShows(
                request.getScreenId(),
                request.getShowDate(),
                request.getShowTime(),
                endTime);

        if (!overlapping.isEmpty()) {
            throw new InvalidOperationException("Show timing conflicts with existing shows");
        }

        // Create show
        Show show = Show.builder()
                .movieId(request.getMovieId())
                .screenId(request.getScreenId())
                .showDate(request.getShowDate())
                .showTime(request.getShowTime())
                .endTime(endTime)
                .basePrice(request.getBasePrice())
                .status(Show.ShowStatus.SCHEDULED)
                .availableSeats(screen.getTotalSeats())
                .build();

        show = showRepository.save(show);

        // Initialize seat inventory
        initializeSeatInventory(show, screen, request.getBasePrice());

        log.info("Show created successfully: {}", show.getId());
        return show;
    }

    /**
     * Update show details
     */
    @Transactional
    public Show updateShow(UUID showId, UUID partnerId, CreateShowRequest request) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        // Validate ownership
        Screen screen = screenRepository.findById(show.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found"));
        Theatre theatre = theatreRepository.findById(screen.getTheatreId())
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));

        if (!theatre.getPartnerId().equals(partnerId)) {
            throw new InvalidOperationException("You don't have permission to update this show");
        }

        // Check if any bookings exist
        List<Booking> bookings = bookingRepository.findByShowId(showId);
        if (!bookings.isEmpty()) {
            throw new InvalidOperationException("Cannot update show with existing bookings");
        }

        // Update show details
        show.setShowDate(request.getShowDate());
        show.setShowTime(request.getShowTime());
        show.setBasePrice(request.getBasePrice());

        Movie movie = movieRepository.findById(show.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found"));
        show.setEndTime(request.getShowTime().plusMinutes(movie.getDurationMinutes() + 30));

        return showRepository.save(show);
    }

    /**
     * Delete show
     */
    @Transactional
    public void deleteShow(UUID showId, UUID partnerId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        // Validate ownership
        Screen screen = screenRepository.findById(show.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException("Screen not found"));
        Theatre theatre = theatreRepository.findById(screen.getTheatreId())
                .orElseThrow(() -> new ResourceNotFoundException("Theatre not found"));

        if (!theatre.getPartnerId().equals(partnerId)) {
            throw new InvalidOperationException("You don't have permission to delete this show");
        }

        // Check if any bookings exist
        List<Booking> bookings = bookingRepository.findByShowId(showId);
        if (!bookings.isEmpty()) {
            throw new InvalidOperationException("Cannot delete show with existing bookings");
        }

        show.setStatus(Show.ShowStatus.CANCELLED);
        showRepository.save(show);

        log.info("Show cancelled: {}", showId);
    }

    /**
     * Browse shows for a movie in theatres (Read scenario)
     */
    public List<ShowDetailsResponse> getShowsForMovie(UUID movieId, String city, LocalDate date) {
        log.info("Fetching shows for movie: {} in city: {} on date: {}", movieId, city, date);

        // Find theatres showing this movie in the city
        List<Theatre> theatres = theatreRepository.findTheatresShowingMovie(movieId, city);

        List<ShowDetailsResponse> showDetails = new ArrayList<>();

        for (Theatre theatre : theatres) {
            List<Screen> screens = screenRepository.findByTheatreId(theatre.getId());

            for (Screen screen : screens) {
                List<Show> shows = showRepository.findShowsByTheatreAndMovie(
                        theatre.getId(), movieId, date);

                for (Show show : shows) {
                    Movie movie = movieRepository.findById(movieId).orElse(null);

                    ShowDetailsResponse detail = ShowDetailsResponse.builder()
                            .showId(show.getId())
                            .movieId(movieId)
                            .movieTitle(movie != null ? movie.getTitle() : "")
                            .theatreName(theatre.getName())
                            .screenName(screen.getName())
                            .city(theatre.getCity())
                            .showDate(show.getShowDate())
                            .showTime(show.getShowTime())
                            .basePrice(show.getBasePrice().toString())
                            .availableSeats(show.getAvailableSeats())
                            .status(show.getStatus().name())
                            .build();

                    showDetails.add(detail);
                }
            }
        }

        // Sort by show time
        showDetails.sort((s1, s2) -> s1.getShowTime().compareTo(s2.getShowTime()));

        return showDetails;
    }

    /**
     * Initialize seat inventory for a new show
     */
    private void initializeSeatInventory(Show show, Screen screen, BigDecimal basePrice) {
        List<Seat> seats = new ArrayList<>();

        // Simple seat layout: Rows A-J, Seats 1-10
        String[] rows = { "A", "B", "C", "D", "E", "F", "G", "H", "I", "J" };
        int seatsPerRow = 10;

        for (String row : rows) {
            Seat.SeatType seatType = Seat.SeatType.REGULAR;
            BigDecimal price = basePrice;

            // Premium rows (A, B, C)
            if (row.equals("A") || row.equals("B") || row.equals("C")) {
                seatType = Seat.SeatType.PREMIUM;
                price = basePrice.multiply(BigDecimal.valueOf(1.5));
            }

            for (int seatNum = 1; seatNum <= seatsPerRow; seatNum++) {
                String seatNumber = row + seatNum;

                Seat seat = Seat.builder()
                        .showId(show.getId())
                        .seatNumber(seatNumber)
                        .rowLabel(row)
                        .seatType(seatType)
                        .status(Seat.SeatStatus.AVAILABLE)
                        .price(price)
                        .build();

                seats.add(seat);
            }
        }

        seatRepository.saveAll(seats);
        log.info("Initialized {} seats for show {}", seats.size(), show.getId());
    }
}
