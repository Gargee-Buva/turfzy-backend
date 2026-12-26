package com.turfbooking.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotBlockRequest {

    @NotNull(message = "Turf ID is required")
    private Integer turfId;

    @NotNull(message = "Date is required")
    private LocalDate date;

    /**
     * Start hour (0-23). Optional if blockFullDay is true.
     */
    private Integer startHour;

    /**
     * End hour (1-24). Optional if blockFullDay is true.
     */
    private Integer endHour;

    /**
     * If true, blocks all operating hours for the given date.
     */
    @Builder.Default
    private Boolean blockFullDay = false;

    @NotBlank(message = "Reason for block is required")
    private String reason;
}
