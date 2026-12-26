package com.turfbooking.controller;

import com.turfbooking.dto.request.LocationRequest;
import com.turfbooking.dto.request.UpdateProfileRequest;
import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.UserProfileResponse;
import com.turfbooking.entity.User;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.PlayerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/player")
@RequiredArgsConstructor
@Tag(name = "Player", description = "Player profile and location management")
@SecurityRequirement(name = "bearerAuth")
public class PlayerController {

    private final PlayerService playerService;
    private final UserRepository userRepository;

    @GetMapping("/profile")
    @Operation(summary = "Get authenticated player's profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer userId = resolveUserId(userDetails);
        return ResponseEntity.ok(ApiResponse.success(playerService.getProfile(userId)));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update player profile (name, phone, password)")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateProfileRequest request) {

        Integer userId = resolveUserId(userDetails);
        UserProfileResponse profile = playerService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully.", profile));
    }

    @PutMapping("/location")
    @Operation(summary = "Update player's last known location",
            description = "Called when the player grants location permission. " +
                    "Persisted for use in future nearby-turf searches.")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateLocation(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody LocationRequest request) {

        Integer userId = resolveUserId(userDetails);
        UserProfileResponse profile = playerService.updateLocation(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Location updated.", profile));
    }

    // =========================================================================
    // Helper — resolve userId from authenticated UserDetails
    // =========================================================================

    private Integer resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return user.getUserId();
    }
}
