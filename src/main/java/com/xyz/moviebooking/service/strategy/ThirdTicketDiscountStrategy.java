package com.xyz.moviebooking.service.strategy;

import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Implementation of third ticket discount (50% off on the 3rd ticket)
 */
@Component
public class ThirdTicketDiscountStrategy implements DiscountStrategy {

    @Value("${app.offers.third-ticket-discount-percent:50}")
    private int discountPercent;

    @Override
    public BigDecimal calculateDiscount(Show show, List<Seat> seats, BigDecimal totalAmount) {
        if (!isApplicable(show, seats)) {
            return BigDecimal.ZERO;
        }

        // Sort seats by price descending and apply discount to 3rd seat
        List<Seat> sortedSeats = seats.stream()
                .sorted((s1, s2) -> s2.getPrice().compareTo(s1.getPrice()))
                .toList();

        // Apply discount to every 3rd seat
        BigDecimal discount = BigDecimal.ZERO;
        for (int i = 2; i < sortedSeats.size(); i += 3) {
            BigDecimal seatPrice = sortedSeats.get(i).getPrice();
            BigDecimal seatDiscount = seatPrice
                    .multiply(BigDecimal.valueOf(discountPercent))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            discount = discount.add(seatDiscount);
        }

        return discount;
    }

    @Override
    public boolean isApplicable(Show show, List<Seat> seats) {
        // Applicable if 3 or more seats are booked
        return seats.size() >= 3;
    }

    @Override
    public String getDescription() {
        return "Get " + discountPercent + "% off on every 3rd ticket";
    }

    @Override
    public String getName() {
        return "THIRD_TICKET_DISCOUNT";
    }
}
