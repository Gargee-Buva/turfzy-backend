package com.turfbooking.repository;

import com.turfbooking.entity.Booking;
import com.turfbooking.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Integer> {

    /** Unpaid bookings created before the cutoff (used to release abandoned slots). */
    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, java.time.LocalDateTime cutoff);

    /**
     * Get all active (non-cancelled) bookings for a turf on a specific date.
     * Used for slot availability calculation.
     */
    List<Booking> findByTurfTurfIdAndBookingDateAndStatusNot(
            Integer turfId, LocalDate bookingDate, BookingStatus status);

    /**
     * Player's own bookings, newest first.
     */
    List<Booking> findByUserUserIdOrderByCreatedAtDesc(Integer userId);

    /**
     * Bookings for all turfs owned by a specific owner, newest first.
     */
    List<Booking> findByTurfOwnerUserIdOrderByCreatedAtDesc(Integer ownerId);

    /**
     * Bookings for a specific turf owned by an owner, newest first.
     */
    List<Booking> findByTurfTurfIdAndTurfOwnerUserIdOrderByCreatedAtDesc(Integer turfId, Integer ownerId);

    /**
     * Count bookings by status for all turfs of an owner.
     */
    @Query("SELECT COUNT(b) FROM Booking b WHERE b.turf.owner.userId = :ownerId AND b.status = :status")
    long countByOwnerAndStatus(@Param("ownerId") Integer ownerId, @Param("status") com.turfbooking.enums.BookingStatus status);

    /**
     * Total revenue (sum of totalAmount for CONFIRMED bookings) for an owner.
     */
    @Query("SELECT COALESCE(SUM(b.totalAmount), 0) FROM Booking b WHERE b.turf.owner.userId = :ownerId AND b.status = 'CONFIRMED'")
    java.math.BigDecimal sumRevenueByOwner(@Param("ownerId") Integer ownerId);

    /**
     * Check if a slot range is already booked (any non-cancelled booking).
     * Overlap: booking.startHour < endHour AND booking.endHour > startHour
     */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.turf.turfId = :turfId
            AND b.bookingDate = :date
            AND b.status != 'CANCELLED'
            AND b.startHour < :endHour
            AND b.endHour > :startHour
            """)
    boolean existsOverlappingBooking(
            @Param("turfId") Integer turfId,
            @Param("date") LocalDate date,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour
    );

    /**
     * Count total reviews to recalculate turf rating.
     */
    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.turf.turfId = :turfId
            AND b.status = 'CONFIRMED'
            """)
    long countConfirmedByTurfId(@Param("turfId") Integer turfId);
}

