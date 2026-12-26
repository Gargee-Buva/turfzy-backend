package com.turfbooking.controller;

import com.turfbooking.dto.request.ReviewRequest;
import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.ReviewResponse;
import com.turfbooking.entity.User;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.ReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews", description = "Turf review submission and listing")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('PLAYER')")
    @Operation(
            summary = "Submit a review (PLAYER only)",
            description = "One review per confirmed booking. Rating must be 1.0–5.0. " +
                    "Automatically updates turf's average rating."
    )
    public ResponseEntity<ApiResponse<ReviewResponse>> submitReview(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ReviewRequest request) {

        Integer userId = resolveUserId(userDetails);
        ReviewResponse review = reviewService.submitReview(userId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Review submitted successfully.", review));
    }

    @GetMapping("/turf/{turfId}")
    @Operation(summary = "Get all reviews for a turf (public)", description = "Returns reviews newest first.")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getTurfReviews(@PathVariable Integer turfId) {
        List<ReviewResponse> reviews = reviewService.getTurfReviews(turfId);
        return ResponseEntity.ok(ApiResponse.success(reviews));
    }

    // =========================================================================
    // Helper
    // =========================================================================

    private Integer resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return user.getUserId();
    }
}
