package com.turfbooking.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SportResponse {

    private Integer sportId;
    private String sportName;
}
