package com.turfbooking.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotBlockResponse {

    private Integer id;
    private Integer turfId;
    private String turfName;
    private LocalDate date;
    private Integer startHour;
    private Integer endHour;
    private String startTime;
    private String endTime;
    private String reason;
}
