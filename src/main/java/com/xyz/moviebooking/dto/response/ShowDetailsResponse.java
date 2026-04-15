package com.xyz.moviebooking.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShowDetailsResponse {
    private UUID showId;
    private UUID movieId;
    private String movieTitle;
    private String theatreName;
    private String screenName;
    private String city;
    private LocalDate showDate;
    private LocalTime showTime;
    private String basePrice;
    private Integer availableSeats;
    private String status;
}
