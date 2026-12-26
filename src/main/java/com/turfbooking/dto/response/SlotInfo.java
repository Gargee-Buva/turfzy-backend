package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;

/**
 * Individual hour slot within a day's availability.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SlotInfo {

    private Integer startHour;
    private Integer endHour;

    /** Human-readable, e.g., "09:00" */
    private String startTime;

    /** Human-readable, e.g., "10:00" */
    private String endTime;

    private BigDecimal pricePerHour;
    private boolean available;

    /**
     * If not available, explains why: "BOOKED" or "BLOCKED"
     */
    private String reason;
}
