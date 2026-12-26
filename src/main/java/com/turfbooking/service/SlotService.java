package com.turfbooking.service;

import com.turfbooking.dto.response.SlotAvailabilityResponse;
import com.turfbooking.dto.response.SlotInfo;
import com.turfbooking.entity.Booking;
import com.turfbooking.entity.SlotBlock;
import com.turfbooking.entity.Turf;
import com.turfbooking.entity.TurfAvailability;
import com.turfbooking.enums.BookingStatus;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.BookingRepository;
import com.turfbooking.repository.SlotBlockRepository;
import com.turfbooking.repository.TurfAvailabilityRepository;
import com.turfbooking.repository.TurfRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SlotService {

    private final TurfRepository turfRepository;
    private final TurfAvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;
    private final SlotBlockRepository slotBlockRepository;

    /**
     * Returns the hour-by-hour slot availability for a turf on a given date.
     * <p>
     * Logic:
     * 1. Check if turf has availability configured for that day of week.
     * 2. Generate hourly slots from openHour to closeHour.
     * 3. Mark slots as unavailable if any confirmed booking overlaps.
     * 4. Mark slots as unavailable if any slot block overlaps.
     * </p>
     */
    @Transactional(readOnly = true)
    public SlotAvailabilityResponse getAvailableSlots(Integer turfId, LocalDate date) {
        Turf turf = turfRepository.findById(turfId)
                .orElseThrow(() -> new ResourceNotFoundException("Turf", "id", turfId));

        String dayOfWeek = date.getDayOfWeek().name(); // e.g., "MONDAY"

        Optional<TurfAvailability> availabilityOpt = availabilityRepository
                .findByTurfTurfIdAndDayOfWeekAndIsActiveTrue(turfId, dayOfWeek);

        if (availabilityOpt.isEmpty()) {
            return SlotAvailabilityResponse.builder()
                    .turfId(turfId)
                    .turfName(turf.getTurfName())
                    .date(date)
                    .dayOfWeek(dayOfWeek)
                    .isOpen(false)
                    .message("This turf is closed on " + capitalize(dayOfWeek.toLowerCase()))
                    .build();
        }

        TurfAvailability availability = availabilityOpt.get();

        // Fetch all non-cancelled bookings for this turf/date
        List<Booking> bookings = bookingRepository
                .findByTurfTurfIdAndBookingDateAndStatusNot(turfId, date, BookingStatus.CANCELLED);

        // Fetch all slot blocks for this turf/date
        List<SlotBlock> blocks = slotBlockRepository.findByTurfTurfIdAndDate(turfId, date);

        // Build hourly slots
        List<SlotInfo> slots = new ArrayList<>();
        int open = availability.getOpenHour();
        int close = availability.getCloseHour();

        for (int hour = open; hour < close; hour++) {
            final int h = hour;
            boolean past = !date.atTime(h, 0).isAfter(BookingService.nowIst());
            boolean booked = bookings.stream()
                    .anyMatch(b -> b.getStartHour() <= h && b.getEndHour() > h);

            boolean blocked = blocks.stream()
                    .anyMatch(bl -> bl.getStartHour() <= h && bl.getEndHour() > h);

            String reason = null;
            if (past) reason = "PAST";
            else if (booked) reason = "BOOKED";
            else if (blocked) reason = "BLOCKED";

            slots.add(SlotInfo.builder()
                    .startHour(h)
                    .endHour(h + 1)
                    .startTime(String.format("%02d:00", h))
                    .endTime(String.format("%02d:00", h + 1))
                    .pricePerHour(availability.getPricePerHour())
                    .available(!booked && !blocked && !past)
                    .reason(reason)
                    .build());
        }

        return SlotAvailabilityResponse.builder()
                .turfId(turfId)
                .turfName(turf.getTurfName())
                .date(date)
                .dayOfWeek(dayOfWeek)
                .isOpen(true)
                .slots(slots)
                .build();
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
