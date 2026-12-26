package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReviewResponse {

    private Integer reviewId;
    private Integer turfId;
    private Integer bookingId;

    private String userName;
    private BigDecimal rating;
    private String comment;
    private LocalDateTime createdAt;
}
