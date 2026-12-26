package com.turfbooking.repository;

import com.turfbooking.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Integer> {

    List<Review> findByTurfTurfIdOrderByCreatedAtDesc(Integer turfId);

    List<Review> findByTurfOwnerUserIdOrderByCreatedAtDesc(Integer ownerId);

    Optional<Review> findByBookingId(Integer bookingId);

    /**
     * Count total reviews for all turfs of an owner.
     */
    @Query("SELECT COUNT(r) FROM Review r WHERE r.turf.owner.userId = :ownerId")
    long countByOwnerId(@Param("ownerId") Integer ownerId);

    /**
     * Average rating across all turfs of an owner.
     */
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.turf.owner.userId = :ownerId")
    java.math.BigDecimal averageRatingByOwner(@Param("ownerId") Integer ownerId);

    boolean existsByBookingId(Integer bookingId);

    Optional<Review> findByUserUserIdAndTurfTurfId(Integer userId, Integer turfId);

    /**
     * Calculate the average rating for a turf (used to update turf.rating after each review).
     */
    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.turf.turfId = :turfId")
    BigDecimal calculateAverageRating(@Param("turfId") Integer turfId);
}
