package com.turfbooking;

import com.turfbooking.entity.Sport;
import com.turfbooking.repository.SportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the sports table on first startup if empty.
 * Runs every time the application starts but only inserts if count == 0.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final SportRepository sportRepository;

    private static final List<String> DEFAULT_SPORTS = List.of(
            "Football",
            "Cricket",
            "Basketball",
            "Badminton",
            "Tennis",
            "Volleyball",
            "Hockey",
            "Rugby",
            "Table Tennis",
            "Kabaddi"
    );

    @Override
    public void run(String... args) {
        if (sportRepository.count() == 0) {
            DEFAULT_SPORTS.forEach(name ->
                    sportRepository.save(Sport.builder().sportName(name).build())
            );
            log.info("✅ Sports seeded: {}", DEFAULT_SPORTS);
        } else {
            log.info("Sports table already populated ({} sports). Skipping seed.", sportRepository.count());
        }
    }
}
