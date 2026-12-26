package com.turfbooking.repository;

import com.turfbooking.entity.Turf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;

public interface TurfRepository extends JpaRepository<Turf, Integer> {

    /** Row-level lock used to serialise concurrent bookings of the same turf (double-booking prevention). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Turf t WHERE t.turfId = :id")
    Optional<Turf> findByIdForUpdate(@Param("id") Integer id);

    /**
     * Find all turfs that support a particular sport.
     */
    @Query("SELECT DISTINCT t FROM Turf t JOIN t.sports s WHERE s.sportId = :sportId")
    List<Turf> findBySportId(@Param("sportId") Integer sportId);

    /**
     * Find all turfs owned by a specific user.
     */
    List<Turf> findByOwnerUserId(Integer ownerId);

    /**
     * Find turfs with nearby filtering using Haversine formula (native SQL).
     * Returns turfs within :radiusKm kilometers sorted by distance.
     */
    @Query(value = """
            SELECT t.*,
                   (6371 * ACOS(
                       COS(RADIANS(:lat)) * COS(RADIANS(t.latitude)) *
                       COS(RADIANS(t.longitude) - RADIANS(:lng)) +
                       SIN(RADIANS(:lat)) * SIN(RADIANS(t.latitude))
                   )) AS distance
            FROM turfs t
            JOIN turf_sports ts ON t.turfId = ts.turfId
            WHERE ts.sport_id = :sportId
            HAVING distance <= :radiusKm
            ORDER BY distance ASC
            """, nativeQuery = true)
    List<Turf> findNearbyBySport(
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("radiusKm") Double radiusKm,
            @Param("sportId") Integer sportId
    );

    /**
     * Find all nearby turfs (any sport) using Haversine formula.
     */
    @Query(value = """
            SELECT t.*,
                   (6371 * ACOS(
                       COS(RADIANS(:lat)) * COS(RADIANS(t.latitude)) *
                       COS(RADIANS(t.longitude) - RADIANS(:lng)) +
                       SIN(RADIANS(:lat)) * SIN(RADIANS(t.latitude))
                   )) AS distance
            FROM turfs t
            HAVING distance <= :radiusKm
            ORDER BY distance ASC
            """, nativeQuery = true)
    List<Turf> findNearby(
            @Param("lat") Double lat,
            @Param("lng") Double lng,
            @Param("radiusKm") Double radiusKm
    );
}
