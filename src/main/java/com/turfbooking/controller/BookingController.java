package com.turfbooking.controller;

import com.turfbooking.dto.request.BookingRequest;
import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.BookingResponse;
import com.turfbooking.entity.User;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.BookingService;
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
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Slot booking and cancellation")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('PLAYER')")
public class BookingController {

    private final BookingService bookingService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(
            summary = "Create a booking (status: PENDING)",
            description = "Books a slot for the selected turf, sport, date, and time range. " +
                    "Returns a PENDING booking. Call /api/payments/pay to confirm and pay."
    )
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BookingRequest request) {

        Integer userId = resolveUserId(userDetails);
        BookingResponse booking = bookingService.createBooking(userId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Booking created. Please complete payment to confirm.", booking));
    }

    @GetMapping("/my")
    @Operation(summary = "Get current player's booking history (newest first)")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getMyBookings(
            @AuthenticationPrincipal UserDetails userDetails) {

        Integer userId = resolveUserId(userDetails);
        List<BookingResponse> bookings = bookingService.getMyBookings(userId);
        return ResponseEntity.ok(ApiResponse.success(bookings));
    }

    @PutMapping("/{bookingId}/cancel")
    @Operation(
            summary = "Cancel a booking",
            description = "Player can cancel a PENDING or CONFIRMED booking."
    )
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer bookingId) {

        Integer userId = resolveUserId(userDetails);
        BookingResponse booking = bookingService.cancelBooking(userId, bookingId);
        return ResponseEntity.ok(ApiResponse.success("Booking cancelled successfully.", booking));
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
