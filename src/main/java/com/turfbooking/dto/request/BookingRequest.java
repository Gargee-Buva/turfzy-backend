package com.turfbooking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingRequest {

    @NotNull(message = "Turf ID is required")
    private Integer turfId;

    @NotNull(message = "Sport ID is required")
    private Integer sportId;

    @NotNull(message = "Booking date is required")
    @FutureOrPresent(message = "Booking date cannot be in the past")
    private LocalDate bookingDate;

    @NotNull(message = "Start hour is required")
    @Min(value = 0, message = "Start hour must be between 0 and 23")
    @Max(value = 23, message = "Start hour must be between 0 and 23")
    private Integer startHour;

    @NotNull(message = "End hour is required")
    @Min(value = 1, message = "End hour must be between 1 and 24")
    @Max(value = 24, message = "End hour must be between 1 and 24")
    private Integer endHour;
}
