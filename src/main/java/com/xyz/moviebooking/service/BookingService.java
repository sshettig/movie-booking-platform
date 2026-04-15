package com.xyz.moviebooking.service;

import com.xyz.moviebooking.dto.request.BookTicketsRequest;
import com.xyz.moviebooking.dto.response.BookingResponse;
import com.xyz.moviebooking.dto.response.PriceCalculationResponse;
import com.xyz.moviebooking.exception.BookingException;
import com.xyz.moviebooking.exception.ResourceNotFoundException;
import com.xyz.moviebooking.model.*;
import com.xyz.moviebooking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for handling booking operations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final OfferService offerService;

    /**
     * Book tickets with seat selection and offer application
     */
    @Transactional
    public BookingResponse bookTickets(UUID customerId, BookTicketsRequest request) {
        log.info("Booking tickets for customer: {}, show: {}, seats: {}",
                customerId, request.getShowId(), request.getSeatIds());

        // 1. Fetch and validate show
        Show show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        if (show.getStatus() != Show.ShowStatus.SCHEDULED) {
            throw new BookingException("Show is not available for booking");
        }

        // 2. Lock and validate seats (pessimistic lock to prevent double booking)
        List<Seat> seats = seatRepository.findByIdInWithLock(request.getSeatIds());

        if (seats.size() != request.getSeatIds().size()) {
            throw new BookingException("Some seats not found");
        }

        // Validate all seats are available
        for (Seat seat : seats) {
            if (seat.getStatus() != Seat.SeatStatus.AVAILABLE) {
                throw new BookingException("Seat " + seat.getSeatNumber() + " is not available");
            }
            if (!seat.getShowId().equals(request.getShowId())) {
                throw new BookingException("Seat does not belong to the specified show");
            }
        }

        // 3. Calculate pricing with offers
        PriceCalculationResponse pricing = offerService.calculatePrice(show, seats);

        // 4. Create booking
        String bookingReference = generateBookingReference();

        Booking booking = Booking.builder()
                .bookingReference(bookingReference)
                .customerId(customerId)
                .showId(show.getId())
                .numberOfSeats(seats.size())
                .totalAmount(pricing.getTotalAmount())
                .discountAmount(pricing.getDiscountAmount())
                .finalAmount(pricing.getFinalAmount())
                .status(Booking.BookingStatus.CONFIRMED)
                .paymentStatus(Booking.PaymentStatus.PENDING)
                .bookingDate(LocalDateTime.now())
                .build();

        booking = bookingRepository.save(booking);

        // 5. Update seat status and create booking-seat associations
        List<BookingSeat> bookingSeats = new ArrayList<>();
        for (Seat seat : seats) {
            seat.setStatus(Seat.SeatStatus.BOOKED);
            seatRepository.save(seat);

            BookingSeat bookingSeat = BookingSeat.builder()
                    .bookingId(booking.getId())
                    .seatId(seat.getId())
                    .price(seat.getPrice())
                    .build();
            bookingSeats.add(bookingSeat);
        }
        bookingSeatRepository.saveAll(bookingSeats);

        // 6. Update available seats count
        show.setAvailableSeats(show.getAvailableSeats() - seats.size());
        showRepository.save(show);

        log.info("Booking created successfully: {}", bookingReference);

        // 7. Build response
        return buildBookingResponse(booking, show, seats, pricing);
    }

    /**
     * Get booking details
     */
    public BookingResponse getBooking(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        Show show = showRepository.findById(booking.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));

        List<BookingSeat> bookingSeats = bookingSeatRepository.findByBookingId(bookingId);
        List<UUID> seatIds = bookingSeats.stream()
                .map(BookingSeat::getSeatId)
                .collect(Collectors.toList());

        List<Seat> seats = seatRepository.findAllById(seatIds);

        PriceCalculationResponse pricing = PriceCalculationResponse.builder()
                .totalAmount(booking.getTotalAmount())
                .discountAmount(booking.getDiscountAmount())
                .finalAmount(booking.getFinalAmount())
                .build();

        return buildBookingResponse(booking, show, seats, pricing);
    }

    /**
     * Cancel booking
     */
    @Transactional
    public void cancelBooking(UUID bookingId, UUID customerId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getCustomerId().equals(customerId)) {
            throw new BookingException("You are not authorized to cancel this booking");
        }

        if (booking.getStatus() != Booking.BookingStatus.CONFIRMED) {
            throw new BookingException("Booking cannot be cancelled");
        }

        // Update booking status
        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        // Release seats
        List<BookingSeat> bookingSeats = bookingSeatRepository.findByBookingId(bookingId);
        for (BookingSeat bookingSeat : bookingSeats) {
            Seat seat = seatRepository.findById(bookingSeat.getSeatId())
                    .orElseThrow(() -> new ResourceNotFoundException("Seat not found"));
            seat.setStatus(Seat.SeatStatus.AVAILABLE);
            seatRepository.save(seat);
        }

        // Update show available seats
        Show show = showRepository.findById(booking.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found"));
        show.setAvailableSeats(show.getAvailableSeats() + booking.getNumberOfSeats());
        showRepository.save(show);

        log.info("Booking cancelled: {}", booking.getBookingReference());
    }

    private String generateBookingReference() {
        return "BK" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private BookingResponse buildBookingResponse(Booking booking, Show show,
            List<Seat> seats, PriceCalculationResponse pricing) {
        Movie movie = movieRepository.findById(show.getMovieId()).orElse(null);
        Screen screen = screenRepository.findById(show.getScreenId()).orElse(null);
        Theatre theatre = screen != null ? theatreRepository.findById(screen.getTheatreId()).orElse(null) : null;

        List<String> seatNumbers = seats.stream()
                .map(Seat::getSeatNumber)
                .collect(Collectors.toList());

        List<String> appliedOffers = pricing.getAppliedOffers() != null ? pricing.getAppliedOffers().stream()
                .map(PriceCalculationResponse.AppliedOfferDetail::getOfferName)
                .collect(Collectors.toList()) : new ArrayList<>();

        return BookingResponse.builder()
                .bookingId(booking.getId())
                .bookingReference(booking.getBookingReference())
                .showId(show.getId())
                .movieTitle(movie != null ? movie.getTitle() : "")
                .theatreName(theatre != null ? theatre.getName() : "")
                .screenName(screen != null ? screen.getName() : "")
                .showDate(show.getShowDate().toString())
                .showTime(show.getShowTime().toString())
                .numberOfSeats(booking.getNumberOfSeats())
                .seatNumbers(seatNumbers)
                .totalAmount(booking.getTotalAmount())
                .discountAmount(booking.getDiscountAmount())
                .finalAmount(booking.getFinalAmount())
                .status(booking.getStatus().name())
                .paymentStatus(booking.getPaymentStatus().name())
                .bookingDate(booking.getBookingDate())
                .appliedOffers(appliedOffers)
                .build();
    }
}
