package com.xyz.moviebooking.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "seats", uniqueConstraints = @UniqueConstraint(columnNames = { "show_id", "seat_number" }), indexes = {
        @Index(name = "idx_seats_show", columnList = "show_id"),
        @Index(name = "idx_seats_status", columnList = "status"),
        @Index(name = "idx_seats_show_status", columnList = "show_id, status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "show_id", nullable = false)
    private UUID showId;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Column(name = "row_label", nullable = false, length = 5)
    private String rowLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "seat_type", length = 50)
    @Builder.Default
    private SeatType seatType = SeatType.REGULAR;

    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    @Builder.Default
    private SeatStatus status = SeatStatus.AVAILABLE;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "reserved_at")
    private LocalDateTime reservedAt;

    @Column(name = "reserved_until")
    private LocalDateTime reservedUntil;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum SeatType {
        REGULAR, PREMIUM, VIP
    }

    public enum SeatStatus {
        AVAILABLE, RESERVED, BOOKED, BLOCKED
    }
}
