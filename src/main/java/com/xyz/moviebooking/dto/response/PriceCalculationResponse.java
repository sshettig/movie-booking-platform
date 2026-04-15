package com.xyz.moviebooking.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceCalculationResponse {
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    private java.util.List<AppliedOfferDetail> appliedOffers;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AppliedOfferDetail {
        private String offerName;
        private String offerCode;
        private String discountType;
        private BigDecimal discountValue;
        private String description;
    }
}
