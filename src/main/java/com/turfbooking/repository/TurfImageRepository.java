package com.turfbooking.repository;

import com.turfbooking.entity.TurfImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TurfImageRepository extends JpaRepository<TurfImage, Integer> {

    Optional<TurfImage> findByTurfTurfIdAndIsPrimaryTrue(Integer turfId);
}
