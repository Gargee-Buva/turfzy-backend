package com.turfbooking.controller;

import com.turfbooking.dto.request.PaymentRequest;
import com.turfbooking.dto.response.ApiResponse;
import com.turfbooking.dto.response.BookingResponse;
import com.turfbooking.dto.response.PaymentResponse;
import com.turfbooking.entity.User;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Dummy payment gateway")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('PLAYER')")
public class PaymentController {

    private final PaymentService paymentService;
    private final UserRepository userRepository;

    @PostMapping("/pay")
    @Operation(
            summary = "Pay for a booking (dummy gateway)",
            description = "Processes payment for a PENDING booking. " +
                    "The dummy gateway always succeeds. " +
                    "On success: booking status → CONFIRMED, confirmation email sent to player."
    )
    public ResponseEntity<ApiResponse<BookingResponse>> pay(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentRequest request) {

        Integer userId = resolveUserId(userDetails);
        BookingResponse booking = paymentService.processPayment(userId, request);
        return ResponseEntity.ok(
                ApiResponse.success("Payment successful! Booking confirmed. Check your email.", booking));
    }

    @GetMapping("/booking/{bookingId}")
    @Operation(summary = "Get payment details for a booking")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Integer bookingId) {

        Integer userId = resolveUserId(userDetails);
        PaymentResponse payment = paymentService.getPaymentByBookingId(userId, bookingId);
        return ResponseEntity.ok(ApiResponse.success(payment));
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
