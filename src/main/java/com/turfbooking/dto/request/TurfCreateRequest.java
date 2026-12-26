package com.turfbooking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurfCreateRequest {

    @NotBlank(message = "Turf name is required")
    private String turfName;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Address is required")
    private String address;

    @NotNull(message = "Latitude is required")
    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private BigDecimal latitude;

    @NotNull(message = "Longitude is required")
    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private BigDecimal longitude;

    @NotNull(message = "Opening time is required (e.g. 06:00:00)")
    private LocalTime openingTime;

    @NotNull(message = "Closing time is required (e.g. 23:00:00)")
    private LocalTime closingTime;

    @NotEmpty(message = "At least one sport ID must be selected")
    private Set<Integer> sportIds;

    /**
     * Primary profile photo URL for the turf
     */
    @NotBlank(message = "Primary profile photo URL is required")
    private String profilePhotoUrl;

    /**
     * Additional photos of turf (optional)
     */
    @Builder.Default
    private List<String> additionalPhotoUrls = new ArrayList<>();

    /**
     * Day-wise pricing and availability schedule.
     * Allows owner to set different pricing for different days or turfs.
     */
    @Builder.Default
    @Valid
    private List<TurfAvailabilityRequest> availability = new ArrayList<>();
}
