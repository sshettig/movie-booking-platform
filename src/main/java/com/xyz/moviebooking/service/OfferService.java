package com.xyz.moviebooking.service;

import com.xyz.moviebooking.dto.response.PriceCalculationResponse;
import com.xyz.moviebooking.model.Seat;
import com.xyz.moviebooking.model.Show;
import com.xyz.moviebooking.service.strategy.DiscountStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for calculating pricing and applying offers
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OfferService {

    private final List<DiscountStrategy> discountStrategies;

    /**
     * Calculate price with all applicable offers
     */
    public PriceCalculationResponse calculatePrice(Show show, List<Seat> seats) {
        BigDecimal totalAmount = seats.stream()
                .map(Seat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PriceCalculationResponse.AppliedOfferDetail> appliedOffers = new ArrayList<>();
        BigDecimal totalDiscount = BigDecimal.ZERO;

        // Apply all applicable discount strategies
        for (DiscountStrategy strategy : discountStrategies) {
            if (strategy.isApplicable(show, seats)) {
                BigDecimal discount = strategy.calculateDiscount(show, seats, totalAmount);

                if (discount.compareTo(BigDecimal.ZERO) > 0) {
                    log.info("Applied discount: {} - Amount: {}", strategy.getName(), discount);

                    appliedOffers.add(PriceCalculationResponse.AppliedOfferDetail.builder()
                            .offerName(strategy.getName())
                            .offerCode(strategy.getName())
                            .discountType("PERCENTAGE")
                            .discountValue(discount)
                            .description(strategy.getDescription())
                            .build());

                    totalDiscount = totalDiscount.add(discount);
                }
            }
        }

        BigDecimal finalAmount = totalAmount.subtract(totalDiscount);

        // Ensure final amount is not negative
        if (finalAmount.compareTo(BigDecimal.ZERO) < 0) {
            finalAmount = BigDecimal.ZERO;
        }

        return PriceCalculationResponse.builder()
                .totalAmount(totalAmount)
                .discountAmount(totalDiscount)
                .finalAmount(finalAmount)
                .appliedOffers(appliedOffers)
                .build();
    }
}
