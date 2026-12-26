package com.turfbooking.repository;

import com.turfbooking.entity.SlotBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SlotBlockRepository extends JpaRepository<SlotBlock, Integer> {

    List<SlotBlock> findByTurfTurfIdAndDate(Integer turfId, LocalDate date);

    List<SlotBlock> findByTurfTurfId(Integer turfId);

    /**
     * Check if any slot block overlaps with the given hour range for a turf/date.
     * Overlap: block.startHour < endHour AND block.endHour > startHour
     */
    @Query("""
            SELECT COUNT(sb) > 0 FROM SlotBlock sb
            WHERE sb.turf.turfId = :turfId
            AND sb.date = :date
            AND sb.startHour < :endHour
            AND sb.endHour > :startHour
            """)
    boolean existsOverlappingBlock(
            @Param("turfId") Integer turfId,
            @Param("date") LocalDate date,
            @Param("startHour") Integer startHour,
            @Param("endHour") Integer endHour
    );
}
