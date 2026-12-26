package com.turfbooking.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurfAvailabilityRequest {

    @NotNull(message = "Day of week is required")
    private String dayOfWeek; // e.g. MONDAY, TUESDAY, etc.

    @NotNull(message = "Open hour is required")
    private Integer openHour;

    @NotNull(message = "Close hour is required")
    private Integer closeHour;

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price per hour must be greater than 0")
    private BigDecimal pricePerHour;

    @Builder.Default
    private Boolean isActive = true;
}
