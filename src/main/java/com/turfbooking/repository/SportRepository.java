package com.turfbooking.repository;

import com.turfbooking.entity.Sport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SportRepository extends JpaRepository<Sport, Integer> {

    Optional<Sport> findBySportNameIgnoreCase(String sportName);

    boolean existsBySportNameIgnoreCase(String sportName);
}
