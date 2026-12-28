package com.turfbooking.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class TurfImageResponse {
    private Integer id;
    private String imgUrl;
    private Boolean isPrimary;
}
