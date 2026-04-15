package com.xyz.moviebooking.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "shows", indexes = {
        @Index(name = "idx_shows_movie", columnList = "movie_id"),
        @Index(name = "idx_shows_screen", columnList = "screen_id"),
        @Index(name = "idx_shows_date", columnList = "show_date"),
        @Index(name = "idx_shows_status", columnList = "status"),
        @Index(name = "idx_shows_movie_date", columnList = "movie_id, show_date")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "movie_id", nullable = false)
    private UUID movieId;

    @Column(name = "screen_id", nullable = false)
    private UUID screenId;

    @Column(name = "show_date", nullable = false)
    private LocalDate showDate;

    @Column(name = "show_time", nullable = false)
    private LocalTime showTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    @Builder.Default
    private ShowStatus status = ShowStatus.SCHEDULED;

    @Column(name = "available_seats", nullable = false)
    private Integer availableSeats;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum ShowStatus {
        SCHEDULED, RUNNING, COMPLETED, CANCELLED
    }
}
