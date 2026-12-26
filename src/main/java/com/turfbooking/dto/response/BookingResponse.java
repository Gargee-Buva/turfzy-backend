package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BookingResponse {

    private Integer bookingId;
    private String playerName;
    private String playerPhone;
    private String playerEmail;
    private Integer turfId;
    private String turfName;
    private String turfAddress;
    private String primaryImage;
    private String sportName;

    private LocalDate bookingDate;
    private Integer startHour;
    private Integer endHour;
    private String startTime;   // e.g., "09:00"
    private String endTime;     // e.g., "11:00"

    private BigDecimal pricePerHour;
    private BigDecimal totalAmount;
    private String status;

    private PaymentResponse payment;

    private LocalDateTime createdAt;
}
