package com.turfbooking.service;

import com.turfbooking.dto.request.PaymentRequest;
import com.turfbooking.dto.response.BookingResponse;
import com.turfbooking.dto.response.PaymentResponse;
import com.turfbooking.entity.Booking;
import com.turfbooking.entity.Payment;
import com.turfbooking.enums.BookingStatus;
import com.turfbooking.enums.PaymentStatus;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.exception.UnauthorizedException;
import com.turfbooking.repository.BookingRepository;
import com.turfbooking.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final EmailService emailService;

    /**
     * Processes a dummy payment for a PENDING booking.
     * <p>
     * Flow:
     * 1. Validate booking belongs to the user and is PENDING.
     * 2. Check no duplicate payment exists.
     * 3. Simulate payment processing (always succeeds).
     * 4. Update booking status to CONFIRMED.
     * 5. Send confirmation email.
     * </p>
     */
    @Transactional
    public BookingResponse processPayment(Integer userId, PaymentRequest request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", request.getBookingId()));

        // Ownership check
        if (!booking.getUser().getUserId().equals(userId)) {
            throw new UnauthorizedException("You can only pay for your own bookings.");
        }

        // Status check
        if (booking.getStatus() != BookingStatus.PENDING) {
            if (booking.getStatus() == BookingStatus.CONFIRMED) {
                throw new BadRequestException("This booking is already paid and confirmed.");
            }
            throw new BadRequestException("Cannot process payment for a " +
                    booking.getStatus().name().toLowerCase() + " booking.");
        }

        // Duplicate payment check
        if (paymentRepository.existsByBookingId(request.getBookingId())) {
            throw new BadRequestException("A payment already exists for this booking.");
        }

        // Validate payment method
        String method = request.getPaymentMethod().toUpperCase().trim();
        validatePaymentMethod(method, request);

        // Generate dummy transaction ID
        String transactionId = generateTransactionId(booking.getId());

        // Create payment record
        Payment payment = Payment.builder()
                .booking(booking)
                .amount(booking.getTotalAmount())
                .paymentMethod(method)
                .transactionId(transactionId)
                .status(PaymentStatus.SUCCESS)  // Dummy gateway always succeeds
                .build();

        paymentRepository.save(payment);

        // Update booking status to CONFIRMED
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setPayment(payment);
        bookingRepository.save(booking);

        log.info("Payment SUCCESS: bookingId={}, txnId={}, amount={}, method={}",
                booking.getId(), transactionId, booking.getTotalAmount(), method);

        // Send booking confirmation email asynchronously
        try {
            emailService.sendBookingConfirmation(booking, payment);
        } catch (Exception e) {
            log.error("Failed to send confirmation email for booking {}: {}",
                    booking.getId(), e.getMessage());
            // Email failure should NOT roll back the transaction
        }

        return bookingService.toResponse(booking);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByBookingId(Integer userId, Integer bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (!booking.getUser().getUserId().equals(userId)) {
            throw new UnauthorizedException("You can only view payments for your own bookings.");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for booking id: " + bookingId));

        return toPaymentResponse(payment, bookingId);
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private void validatePaymentMethod(String method, PaymentRequest request) {
        switch (method) {
            case "CREDIT_CARD", "DEBIT_CARD" -> {
                if (request.getCardNumber() == null || request.getCardNumber().isBlank()) {
                    throw new BadRequestException("Card number is required for " + method + ".");
                }
                // Basic card number length check (dummy validation)
                String cleaned = request.getCardNumber().replaceAll("\\s+", "");
                if (cleaned.length() < 13 || cleaned.length() > 19) {
                    throw new BadRequestException("Invalid card number.");
                }
            }
            case "UPI" -> {
                if (request.getUpiId() == null || request.getUpiId().isBlank()) {
                    throw new BadRequestException("UPI ID is required for UPI payments.");
                }
                if (!request.getUpiId().contains("@")) {
                    throw new BadRequestException("Invalid UPI ID format. Expected: id@provider");
                }
            }
            case "NET_BANKING", "WALLET" -> {
                // No specific validation for dummy gateway
            }
            default -> throw new BadRequestException(
                    "Unsupported payment method: " + method +
                            ". Valid options: CREDIT_CARD, DEBIT_CARD, UPI, NET_BANKING, WALLET");
        }
    }

    private String generateTransactionId(Integer bookingId) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String unique = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return String.format("TXN_%s_BK%d_%s", date, bookingId, unique);
    }

    private PaymentResponse toPaymentResponse(Payment payment, Integer bookingId) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .bookingId(bookingId)
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .transactionId(payment.getTransactionId())
                .status(payment.getStatus().name())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
