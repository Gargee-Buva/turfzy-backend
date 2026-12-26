package com.turfbooking.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "turf_availability")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TurfAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turfId", nullable = false)
    private Turf turf;

    /**
     * Day of week in uppercase English: MONDAY, TUESDAY, WEDNESDAY,
     * THURSDAY, FRIDAY, SATURDAY, SUNDAY.
     * Matches Java's DayOfWeek.name().
     */
    @Column(name = "day_of_week", nullable = false, length = 20)
    private String dayOfWeek;

    /**
     * Opening hour (0–23) for this day.
     * e.g., 6 means turf opens at 06:00.
     */
    @Column(name = "open_hour", nullable = false)
    private Integer openHour;

    /**
     * Closing hour (0–23) for this day.
     * e.g., 22 means turf closes at 22:00 (last slot is 21:00–22:00).
     */
    @Column(name = "close_hour", nullable = false)
    private Integer closeHour;

    @Column(name = "price_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
