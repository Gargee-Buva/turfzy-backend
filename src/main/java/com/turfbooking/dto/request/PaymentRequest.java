package com.turfbooking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Dummy payment request.
 * Card details are accepted but not validated against any real gateway —
 * this is purely for demonstrating the payment flow UI.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {

    @NotNull(message = "Booking ID is required")
    private Integer bookingId;

    /**
     * Accepted values: CREDIT_CARD, DEBIT_CARD, UPI, NET_BANKING, WALLET
     */
    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    // ---- Card details (used for CREDIT_CARD / DEBIT_CARD, optional for others) ----
    private String cardNumber;
    private String cardHolderName;
    private String expiryMonth;
    private String expiryYear;
    private String cvv;

    // ---- UPI (used for UPI) ----
    private String upiId;

    // ---- Net Banking / Wallet ----
    private String bankCode;
    private String walletProvider;
}
