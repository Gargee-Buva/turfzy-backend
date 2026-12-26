package com.turfbooking.repository;

import com.turfbooking.entity.TurfAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TurfAvailabilityRepository extends JpaRepository<TurfAvailability, Integer> {

    List<TurfAvailability> findByTurfTurfIdAndIsActiveTrue(Integer turfId);

    Optional<TurfAvailability> findByTurfTurfIdAndDayOfWeekAndIsActiveTrue(Integer turfId, String dayOfWeek);
}
