package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lightweight turf card used in listing screens.
 * Includes distance (null if no location provided), primary image, and min price.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TurfSummaryResponse {

    private Integer turfId;
    private String turfName;
    private String address;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal rating;

    /** Distance from player's location in km. Null if no location was provided. */
    private Double distanceKm;

    /** URL of the primary image. Null if no images uploaded. */
    private String primaryImage;

    private List<String> sports;

    private String openingTime;
    private String closingTime;

    /** Minimum price per hour across all active availability slots. */
    private BigDecimal minPricePerHour;
}
