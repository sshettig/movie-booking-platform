package com.xyz.moviebooking.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "offers", uniqueConstraints = @UniqueConstraint(columnNames = "code"), indexes = {
        @Index(name = "idx_offers_code", columnList = "code"),
        @Index(name = "idx_offers_active", columnList = "is_active")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Offer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 50)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 50)
    private DiscountType discountType;

    @Column(name = "discount_value", precision = 10, scale = 2)
    private java.math.BigDecimal discountValue;

    @Column(name = "min_tickets")
    @Builder.Default
    private Integer minTickets = 1;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "applicable_cities", columnDefinition = "text[]")
    private List<String> applicableCities;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "applicable_theatres", columnDefinition = "uuid[]")
    private List<UUID> applicableTheatres;

    @Column(name = "valid_from", nullable = false)
    private LocalDateTime validFrom;

    @Column(name = "valid_until", nullable = false)
    private LocalDateTime validUntil;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "is_stackable")
    @Builder.Default
    private Boolean isStackable = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum DiscountType {
        PERCENTAGE, FLAT, THIRD_TICKET, AFTERNOON
    }
}
