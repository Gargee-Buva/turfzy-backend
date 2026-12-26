package com.turfbooking.controller;

import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.SportResponse;
import com.turfbooking.service.SportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sports")
@RequiredArgsConstructor
@Tag(name = "Sports", description = "Available sports for turf filtering")
public class SportController {

    private final SportService sportService;

    @GetMapping
    @Operation(
            summary = "Get all available sports (public)",
            description = "Returns list of all sports. Player selects a sport on the home screen to filter turfs."
    )
    public ResponseEntity<ApiResponse<List<SportResponse>>> getAllSports() {
        List<SportResponse> sports = sportService.getAllSports();
        return ResponseEntity.ok(ApiResponse.success(sports));
    }
}
