package com.xyz.moviebooking.service.strategy;

import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;

import java.math.BigDecimal;
import java.util.List;

/**
 * Strategy interface for calculating discounts
 */
public interface DiscountStrategy {

    /**
     * Calculate discount for the given booking
     * 
     * @param show        The show being booked
     * @param seats       List of seats being booked
     * @param totalAmount Total amount before discount
     * @return Discount amount
     */
    BigDecimal calculateDiscount(Show show, List<Seat> seats, BigDecimal totalAmount);

    /**
     * Check if this discount strategy is applicable
     */
    boolean isApplicable(Show show, List<Seat> seats);

    /**
     * Get discount description
     */
    String getDescription();

    /**
     * Get discount name/code
     */
    String getName();
}
