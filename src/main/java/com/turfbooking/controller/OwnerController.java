package com.turfbooking.controller;

import com.turfbooking.dto.request.*;
import com.turfbooking.dto.response.*;
import com.turfbooking.entity.User;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.CloudinaryService;
import com.turfbooking.service.OwnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/owner")
@RequiredArgsConstructor
@Tag(name = "Owner Operations", description = "Endpoints for Turf Owners — turf management, slot blocking, bookings & reviews")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('OWNER')")
public class OwnerController {

    private final OwnerService ownerService;
    private final UserRepository userRepository;
    private final CloudinaryService cloudinaryService;

    // =========================================================================
    // TURF MANAGEMENT
    // =========================================================================

    @PostMapping("/turfs")
    @Operation(summary = "Add a new turf with profile photo, gallery photos, and pricing schedule")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> addTurf(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody TurfCreateRequest request) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse turf = ownerService.addTurf(ownerId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Turf added successfully", turf));
    }

    @GetMapping("/turfs")
    @Operation(summary = "Get all turfs owned by the authenticated owner")
    public ResponseEntity<ApiResponse<List<TurfSummaryResponse>>> getMyTurfs(
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer ownerId = resolveUserId(userDetails);
        List<TurfSummaryResponse> turfs = ownerService.getOwnerTurfs(ownerId);
        return ResponseEntity.ok(ApiResponse.success(turfs));
    }

    @PutMapping("/turfs/{turfId}")
    @Operation(summary = "Update turf details (name, description, location, sports, hours)")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> updateTurf(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @Valid @RequestBody TurfUpdateRequest request) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse updated = ownerService.updateTurf(ownerId, turfId, request);
        return ResponseEntity.ok(ApiResponse.success("Turf updated successfully", updated));
    }

    @DeleteMapping("/turfs/{turfId}")
    @Operation(summary = "Delete a turf")
    public ResponseEntity<ApiResponse<Void>> deleteTurf(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId) {

        Integer ownerId = resolveUserId(userDetails);
        ownerService.deleteTurf(ownerId, turfId);
        return ResponseEntity.ok(ApiResponse.success("Turf deleted successfully", null));
    }

    // =========================================================================
    // IMAGE / PHOTO UPLOAD (Multipart)
    // =========================================================================

    @PostMapping(value = "/turfs/{turfId}/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a photo for a turf via multipart file")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> uploadTurfImage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "isPrimary", defaultValue = "false") Boolean isPrimary) {

        if (file.isEmpty()) {
            throw new BadRequestException("Image file cannot be empty.");
        }
        try {
            Integer ownerId = resolveUserId(userDetails);
            String imageUrl = cloudinaryService.uploadImage(file, "turfs");
            TurfImageRequest imgRequest = TurfImageRequest.builder()
                    .imgUrl(imageUrl)
                    .isPrimary(isPrimary)
                    .build();
            TurfDetailResponse turf = ownerService.addTurfImage(ownerId, turfId, imgRequest);
            return ResponseEntity.ok(ApiResponse.success("Photo uploaded successfully", turf));
        } catch (IOException e) {
            throw new BadRequestException("Failed to upload image: " + e.getMessage());
        }
    }

    @PostMapping("/turfs/{turfId}/images")
    @Operation(summary = "Add a photo to turf by URL (if already hosted externally)")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> addTurfImageByUrl(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @Valid @RequestBody TurfImageRequest request) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse turf = ownerService.addTurfImage(ownerId, turfId, request);
        return ResponseEntity.ok(ApiResponse.success("Photo added successfully", turf));
    }

    @PutMapping("/turfs/{turfId}/images/{imageId}/primary")
    @Operation(summary = "Set a photo as primary profile photo")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> setPrimaryImage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @PathVariable Integer imageId) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse turf = ownerService.setPrimaryImage(ownerId, turfId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Primary profile photo updated", turf));
    }

    @DeleteMapping("/turfs/{turfId}/images/{imageId}")
    @Operation(summary = "Delete a photo from turf")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> deleteTurfImage(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @PathVariable Integer imageId) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse turf = ownerService.deleteTurfImage(ownerId, turfId, imageId);
        return ResponseEntity.ok(ApiResponse.success("Photo deleted successfully", turf));
    }

    // =========================================================================
    // OWNER PROFILE PHOTO UPLOAD
    // =========================================================================

    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload owner profile photo")
    public ResponseEntity<ApiResponse<String>> uploadOwnerProfilePhoto(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) throw new BadRequestException("Image file cannot be empty.");
        try {
            String url = cloudinaryService.uploadImage(file, "profiles");
            ownerService.updateProfilePhoto(resolveUserId(userDetails), url);
            return ResponseEntity.ok(ApiResponse.success("Profile photo updated", url));
        } catch (IOException e) {
            throw new BadRequestException("Failed to upload image: " + e.getMessage());
        }
    }

    // =========================================================================
    // PRICING & AVAILABILITY
    // =========================================================================

    @PutMapping("/turfs/{turfId}/pricing")
    @Operation(summary = "Set or update differential pricing and hours per day for a turf")
    public ResponseEntity<ApiResponse<TurfDetailResponse>> updatePricing(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @Valid @RequestBody List<TurfAvailabilityRequest> requests) {

        Integer ownerId = resolveUserId(userDetails);
        TurfDetailResponse turf = ownerService.updateAvailabilityPricing(ownerId, turfId, requests);
        return ResponseEntity.ok(ApiResponse.success("Pricing and schedule updated successfully", turf));
    }

    // =========================================================================
    // SLOT BLOCKING
    // =========================================================================

    @PostMapping("/slots/block")
    @Operation(summary = "Block a specific slot or entire day for a turf")
    public ResponseEntity<ApiResponse<SlotBlockResponse>> blockSlot(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody SlotBlockRequest request) {

        Integer ownerId = resolveUserId(userDetails);
        SlotBlockResponse response = ownerService.blockSlot(ownerId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Slot blocked successfully", response));
    }

    @GetMapping("/turfs/{turfId}/slots/blocks")
    @Operation(summary = "Get all blocked slots for a turf (optionally filtered by date)")
    public ResponseEntity<ApiResponse<List<SlotBlockResponse>>> getBlockedSlots(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer turfId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        Integer ownerId = resolveUserId(userDetails);
        List<SlotBlockResponse> blocks = ownerService.getBlockedSlots(ownerId, turfId, date);
        return ResponseEntity.ok(ApiResponse.success(blocks));
    }

    @DeleteMapping("/slots/blocks/{blockId}")
    @Operation(summary = "Unblock a slot")
    public ResponseEntity<ApiResponse<Void>> unblockSlot(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer blockId) {

        Integer ownerId = resolveUserId(userDetails);
        ownerService.unblockSlot(ownerId, blockId);
        return ResponseEntity.ok(ApiResponse.success("Slot unblocked successfully", null));
    }

    // =========================================================================
    // BOOKINGS MANAGEMENT
    // =========================================================================

    @GetMapping("/bookings")
    @Operation(summary = "View bookings across owner's turfs (optionally filtered by turfId)")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getOwnerBookings(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) Integer turfId) {

        Integer ownerId = resolveUserId(userDetails);
        List<BookingResponse> bookings = ownerService.getOwnerBookings(ownerId, turfId);
        return ResponseEntity.ok(ApiResponse.success(bookings));
    }

    @PutMapping("/bookings/{bookingId}/cancel")
    @Operation(summary = "Owner cancels a booking on their turf")
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBookingAsOwner(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer bookingId,
            @RequestParam(defaultValue = "Cancelled by turf owner") String reason) {

        Integer ownerId = resolveUserId(userDetails);
        BookingResponse response = ownerService.cancelBookingAsOwner(ownerId, bookingId, reason);
        return ResponseEntity.ok(ApiResponse.success("Booking cancelled by owner", response));
    }

    // =========================================================================
    // REVIEWS
    // =========================================================================

    @GetMapping("/reviews")
    @Operation(summary = "View reviews for owner's turfs (optionally filtered by turfId)")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getOwnerReviews(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) Integer turfId) {

        Integer ownerId = resolveUserId(userDetails);
        List<ReviewResponse> reviews = ownerService.getOwnerReviews(ownerId, turfId);
        return ResponseEntity.ok(ApiResponse.success(reviews));
    }

    // =========================================================================
    // DASHBOARD STATS
    // =========================================================================

    @GetMapping("/dashboard")
    @Operation(summary = "Get owner dashboard stats (total turfs, bookings, revenue, avg rating)")
    public ResponseEntity<ApiResponse<OwnerDashboardResponse>> getDashboard(
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer ownerId = resolveUserId(userDetails);
        OwnerDashboardResponse dashboard = ownerService.getDashboardStats(ownerId);
        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }

    // =========================================================================
    // HELPER
    // =========================================================================

    private Integer resolveUserId(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return user.getUserId();
    }
}
