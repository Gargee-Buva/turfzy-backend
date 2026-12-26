package com.turfbooking.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserProfileResponse {

    private Integer userId;
    private String userName;
    private String email;
    private String phone;
    private String role;
    private Double lastLatitude;
    private Double lastLongitude;
    private String profilePhotoUrl;
    private LocalDateTime createdAt;
}
