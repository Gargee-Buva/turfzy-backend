package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Full slot availability response for a turf on a specific date.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SlotAvailabilityResponse {

    private Integer turfId;
    private String turfName;
    private LocalDate date;
    private String dayOfWeek;

    /** False if the turf has no availability configured for this day */
    private boolean isOpen;

    /** Null or empty if isOpen = false */
    private List<SlotInfo> slots;

    private String message;
}
