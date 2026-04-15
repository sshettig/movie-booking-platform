package com.xyz.moviebooking.service.strategy;

import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.List;

/**
 * Implementation of afternoon show discount (20% off for shows between 12 PM -
 * 4 PM)
 */
@Component
public class AfternoonShowDiscountStrategy implements DiscountStrategy {

    @Value("${app.offers.afternoon-discount-percent:20}")
    private int discountPercent;

    @Value("${app.offers.afternoon-start-hour:12}")
    private int afternoonStartHour;

    @Value("${app.offers.afternoon-end-hour:16}")
    private int afternoonEndHour;

    @Override
    public BigDecimal calculateDiscount(Show show, List<Seat> seats, BigDecimal totalAmount) {
        if (!isApplicable(show, seats)) {
            return BigDecimal.ZERO;
        }

        return totalAmount
                .multiply(BigDecimal.valueOf(discountPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean isApplicable(Show show, List<Seat> seats) {
        LocalTime showTime = show.getShowTime();
        LocalTime afternoonStart = LocalTime.of(afternoonStartHour, 0);
        LocalTime afternoonEnd = LocalTime.of(afternoonEndHour, 0);

        // Check if show time is between afternoon hours
        return !showTime.isBefore(afternoonStart) && showTime.isBefore(afternoonEnd);
    }

    @Override
    public String getDescription() {
        return "Get " + discountPercent + "% off on afternoon shows (" +
                afternoonStartHour + ":00 - " + afternoonEndHour + ":00)";
    }

    @Override
    public String getName() {
        return "AFTERNOON_SHOW_DISCOUNT";
    }
}
