package com.turfbooking.controller;

import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.SlotAvailabilityResponse;
import com.turfbooking.dto.response.TurfDetailResponse;
import com.turfbooking.dto.response.TurfSummaryResponse;
import com.turfbooking.entity.User;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.SlotService;
import com.turfbooking.service.TurfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/turfs")
@RequiredArgsConstructor
@Tag(name = "Turfs", description = "Turf discovery, detail, and slot availability")
public class TurfController {

    private final TurfService turfService;
    private final SlotService slotService;
    private final UserRepository userRepository;

    /**
     * Main turf listing endpoint.
     * <p>
     * Smart location logic (priority order):
     * 1. If lat & lng provided → show nearby turfs within radius
     * 2. Else if user is logged in → check saved lastLatitude/lastLongitude
     * 3. Else → return all turfs (optionally filtered by sportId)
     * </p>
     */
    @GetMapping
    @Operation(
            summary = "List turfs (smart location-based)",
            description = "Returns turfs filtered by sport and optionally sorted by distance. " +
                    "If no location provided and user is logged in, uses their saved last location. " +
                    "Falls back to all turfs if no location is available."
    )
    public ResponseEntity<ApiResponse<List<TurfSummaryResponse>>> getTurfs(
            @Parameter(description = "Filter by sport ID") @RequestParam(required = false) Integer sportId,
            @Parameter(description = "Current latitude (optional)") @RequestParam(required = false) Double lat,
            @Parameter(description = "Current longitude (optional)") @RequestParam(required = false) Double lng,
            @Parameter(description = "Search radius in km (default 10)") @RequestParam(required = false) Double radius,
            @Parameter(description = "Sort: distance_asc | distance_desc | price_asc | price_desc") @RequestParam(required = false) String sortBy,
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer userId = resolveUserId(userDetails);
        List<TurfSummaryResponse> turfs = turfService.getTurfsForPlayer(sportId, lat, lng, radius, userId);
        if (sortBy != null) {
            java.util.Comparator<TurfSummaryResponse> byDist = java.util.Comparator.comparing(
                    TurfSummaryResponse::getDistanceKm, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
            java.util.Comparator<TurfSummaryResponse> byPrice = java.util.Comparator.comparing(
                    TurfSummaryResponse::getMinPricePerHour, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
            turfs = new java.util.ArrayList<>(turfs);
            switch (sortBy.toLowerCase()) {
                case "distance_asc" -> turfs.sort(byDist);
                case "distance_desc" -> turfs.sort(byDist.reversed());
                case "price_asc" -> turfs.sort(byPrice);
                case "price_desc" -> turfs.sort(byPrice.reversed());
                default -> { }
            }
        }
        return ResponseEntity.ok(ApiResponse.success(turfs));
    }

    @GetMapping("/{turfId}")
    @Operation(summary = "Get full turf detail including images, sports, and weekly schedule")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> getTurfDetail(@PathVariable Integer turfId) {
        TurfDetailResponse detail = turfService.getTurfById(turfId);
        return ResponseEntity.ok(ApiResponse.success(detail));
    }

    @GetMapping("/{turfId}/slots")
    @Operation(
            summary = "Get slot availability for a specific date",
            description = "Returns hour-by-hour slot availability. Each slot shows price, " +
                    "availability status, and reason if unavailable (BOOKED or BLOCKED)."
    )
    public ResponseEntity<ApiResponse<SlotAvailabilityResponse>> getSlots(
            @PathVariable Integer turfId,
            @Parameter(description = "Date in yyyy-MM-dd format", example = "2024-01-15")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        SlotAvailabilityResponse slots = slotService.getAvailableSlots(turfId, date);
        return ResponseEntity.ok(ApiResponse.success(slots));
    }

    // =========================================================================
    // Helper
    // =========================================================================

    private Integer resolveUserId(UserDetails userDetails) {
        if (userDetails == null) return null;
        Optional<User> userOpt = userRepository.findByEmail(userDetails.getUsername());
        return userOpt.map(User::getUserId).orElse(null);
    }
}
