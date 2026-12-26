package com.turfbooking.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurfImageRequest {

    @NotBlank(message = "Image URL is required")
    private String imgUrl;

    @Builder.Default
    private Boolean isPrimary = false;
}
