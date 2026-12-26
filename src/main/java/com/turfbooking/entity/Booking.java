package com.turfbooking.entity;

import com.turfbooking.enums.BookingStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "bookings",
        indexes = {
                @Index(name = "bookings_turfid_booking_date_status_index", columnList = "turfId, booking_date, status"),
                @Index(name = "bookings_userid_createdat_index", columnList = "userId, createdAt")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "userId", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "turfId", nullable = false)
    private Turf turf;

    /**
     * The sport selected by the player when booking.
     * This field is added beyond the original schema for better UX.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sportId")
    private Sport sport;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    /** Start hour (inclusive), 0–23 */
    @Column(name = "start_hour", nullable = false)
    private Integer startHour;

    /** End hour (exclusive), 0–23 */
    @Column(name = "end_hour", nullable = false)
    private Integer endHour;

    @Column(name = "price_per_hour", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerHour;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Payment payment;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
