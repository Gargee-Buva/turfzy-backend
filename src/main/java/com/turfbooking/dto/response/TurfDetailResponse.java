package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Full turf detail including images, sports, weekly availability schedule.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TurfDetailResponse {

    private Integer turfId;
    private String turfName;
    private String description;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal rating;
    private String openingTime;
    private String closingTime;

    private List<String> imageUrls;
    private List<TurfImageResponse> images;
    private String primaryImage;
    private List<String> sports;

    /** Owner info (public-facing only: name) */
    private String ownerName;

    /** Weekly availability schedule with pricing */
    private List<AvailabilitySchedule> availabilitySchedule;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AvailabilitySchedule {
        private String dayOfWeek;
        private Integer openHour;
        private Integer closeHour;
        private String openTime;   // e.g., "06:00"
        private String closeTime;  // e.g., "22:00"
        private BigDecimal pricePerHour;
        private Boolean isActive;
    }
}
