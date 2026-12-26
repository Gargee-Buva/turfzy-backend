package com.turfbooking.service;

import com.turfbooking.entity.Booking;
import com.turfbooking.entity.Payment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    /**
     * Sends an HTML booking confirmation email to the player.
     * Called after payment is successfully processed.
     */
    public void sendBookingConfirmation(Booking booking, Payment payment) throws MessagingException {
        String playerEmail = booking.getUser().getEmail();
        String playerName = booking.getUser().getUserName();
        String turfName = booking.getTurf().getTurfName();
        String turfAddress = booking.getTurf().getAddress();
        String sportName = booking.getSport() != null ? booking.getSport().getSportName() : "N/A";
        String bookingDate = booking.getBookingDate().toString();
        String startTime = String.format("%02d:00", booking.getStartHour());
        String endTime = String.format("%02d:00", booking.getEndHour());
        String totalAmount = "₹" + booking.getTotalAmount().toPlainString();
        String transactionId = payment.getTransactionId();
        String paymentMethod = payment.getPaymentMethod().replace("_", " ");

        String subject = "✅ Booking Confirmed – " + turfName + " | " + bookingDate;
        String htmlBody = buildConfirmationEmail(
                playerName, turfName, turfAddress, sportName,
                bookingDate, startTime, endTime, totalAmount,
                transactionId, paymentMethod, String.valueOf(booking.getId())
        );

        sendHtmlAsync(playerEmail, subject, htmlBody);
        log.info("Confirmation email queued for {} (booking {})", playerEmail, booking.getId());
    }

        /**
     * Notifies the player (and the turf owner) that a booking was cancelled.
     * Must be called inside a transaction (reads lazy associations); the actual
     * SMTP send happens asynchronously and never fails the caller.
     */
    public void sendCancellationNotification(Booking booking, String cancelledBy, String reason) {
        try {
            String turfName = booking.getTurf().getTurfName();
            String date = booking.getBookingDate().toString();
            String time = String.format("%02d:00 - %02d:00", booking.getStartHour(), booking.getEndHour());
            String amount = "INR " + booking.getTotalAmount().toPlainString();
            String refundNote = booking.getPayment() != null
                    ? "Your payment will be refunded to the original payment method." : "No payment was taken for this booking.";

            String playerHtml = cancellationHtml("Hi " + booking.getUser().getUserName() + ",",
                    "Your booking #" + booking.getId() + " at <b>" + turfName + "</b> has been cancelled by " + cancelledBy + ".",
                    date, time, amount, reason, refundNote);
            sendHtmlAsync(booking.getUser().getEmail(), "Booking Cancelled - " + turfName + " | " + date, playerHtml);

            if (!"the turf owner".equals(cancelledBy)) {
                String ownerHtml = cancellationHtml("Hi " + booking.getTurf().getOwner().getUserName() + ",",
                        "Booking #" + booking.getId() + " for <b>" + turfName + "</b> was cancelled by " + cancelledBy + ". The slot is open again.",
                        date, time, amount, reason, "");
                sendHtmlAsync(booking.getTurf().getOwner().getEmail(), "Booking Cancelled - " + turfName + " | " + date, ownerHtml);
            }
        } catch (Exception e) {
            log.error("Failed to prepare cancellation email for booking {}: {}", booking.getId(), e.getMessage());
        }
    }

    private String cancellationHtml(String greeting, String message, String date, String time,
                                    String amount, String reason, String note) {
        return "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;border:1px solid #e5e7eb;border-radius:12px;overflow:hidden\">"
                + "<div style=\"background:#dc2626;color:#fff;padding:20px;font-size:20px;font-weight:bold\">Booking Cancelled</div>"
                + "<div style=\"padding:20px;color:#111827\"><p>" + greeting + "</p><p>" + message + "</p>"
                + "<table style=\"width:100%;border-collapse:collapse\">"
                + "<tr><td style=\"padding:6px 0;color:#6b7280\">Date</td><td><b>" + date + "</b></td></tr>"
                + "<tr><td style=\"padding:6px 0;color:#6b7280\">Time</td><td><b>" + time + "</b></td></tr>"
                + "<tr><td style=\"padding:6px 0;color:#6b7280\">Amount</td><td><b>" + amount + "</b></td></tr>"
                + "<tr><td style=\"padding:6px 0;color:#6b7280\">Reason</td><td>" + (reason == null ? "-" : reason) + "</td></tr></table>"
                + "<p style=\"color:#6b7280\">" + note + "</p></div></div>";
    }

    private void sendHtmlAsync(String to, String subject, String html) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setFrom(fromEmail);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(html, true);
                mailSender.send(message);
                log.info("Email '{}' sent to {}", subject, to);
            } catch (Exception e) {
                log.error("Failed to send email '{}' to {}: {}", subject, to, e.getMessage());
            }
        });
    }

    private String buildConfirmationEmail(
            String playerName, String turfName, String turfAddress,
            String sportName, String bookingDate, String startTime, String endTime,
            String totalAmount, String transactionId, String paymentMethod, String bookingId) {

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Booking Confirmation</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f0f4f8;font-family:'Segoe UI',Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background:#f0f4f8;padding:40px 0;">
                    <tr>
                      <td align="center">
                        <table width="600" cellpadding="0" cellspacing="0" style="background:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                          
                          <!-- Header -->
                          <tr>
                            <td style="background:linear-gradient(135deg,#1a73e8,#0d47a1);padding:40px 40px 30px;text-align:center;">
                              <div style="font-size:48px;margin-bottom:12px;">🏟️</div>
                              <h1 style="color:#ffffff;margin:0;font-size:26px;font-weight:700;letter-spacing:-0.5px;">
                                Booking Confirmed!
                              </h1>
                              <p style="color:rgba(255,255,255,0.85);margin:8px 0 0;font-size:15px;">
                                Get ready to play, %s!
                              </p>
                            </td>
                          </tr>
                          
                          <!-- Booking Details Card -->
                          <tr>
                            <td style="padding:32px 40px 0;">
                              <div style="background:#f8faff;border:1px solid #e3eaff;border-radius:12px;padding:24px;">
                                <h2 style="margin:0 0 20px;font-size:18px;color:#1a1a2e;font-weight:600;">
                                  📋 Booking Details
                                </h2>
                                
                                <table width="100%%" cellpadding="0" cellspacing="0">
                                  <tr>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">TURF</span>
                                    </td>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;text-align:right;">
                                      <span style="color:#1a1a2e;font-size:14px;font-weight:600;">%s</span>
                                    </td>
                                  </tr>
                                  <tr>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">ADDRESS</span>
                                    </td>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;text-align:right;">
                                      <span style="color:#1a1a2e;font-size:14px;">%s</span>
                                    </td>
                                  </tr>
                                  <tr>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">SPORT</span>
                                    </td>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;text-align:right;">
                                      <span style="color:#1a1a2e;font-size:14px;font-weight:600;">%s</span>
                                    </td>
                                  </tr>
                                  <tr>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">DATE</span>
                                    </td>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;text-align:right;">
                                      <span style="color:#1a1a2e;font-size:14px;font-weight:600;">%s</span>
                                    </td>
                                  </tr>
                                  <tr>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">TIME</span>
                                    </td>
                                    <td style="padding:8px 0;border-bottom:1px solid #eef0f5;text-align:right;">
                                      <span style="color:#1a1a2e;font-size:14px;font-weight:600;">%s – %s</span>
                                    </td>
                                  </tr>
                                  <tr>
                                    <td style="padding:12px 0 0;">
                                      <span style="color:#6b7280;font-size:13px;font-weight:500;">TOTAL PAID</span>
                                    </td>
                                    <td style="padding:12px 0 0;text-align:right;">
                                      <span style="color:#1a73e8;font-size:20px;font-weight:700;">%s</span>
                                    </td>
                                  </tr>
                                </table>
                              </div>
                            </td>
                          </tr>
                          
                          <!-- Payment Info -->
                          <tr>
                            <td style="padding:20px 40px 0;">
                              <div style="background:#f0fdf4;border:1px solid #bbf7d0;border-radius:12px;padding:16px 20px;">
                                <div style="display:flex;align-items:center;margin-bottom:8px;">
                                  <span style="font-size:16px;margin-right:8px;">✅</span>
                                  <span style="color:#166534;font-size:14px;font-weight:600;">Payment Successful</span>
                                </div>
                                <p style="margin:0;color:#4b5563;font-size:13px;">
                                  <strong>Transaction ID:</strong> %s<br>
                                  <strong>Payment Method:</strong> %s<br>
                                  <strong>Booking ID:</strong> #%s
                                </p>
                              </div>
                            </td>
                          </tr>
                          
                          <!-- Footer -->
                          <tr>
                            <td style="padding:32px 40px 40px;text-align:center;">
                              <p style="color:#6b7280;font-size:13px;margin:0 0 16px;">
                                Questions? Reply to this email or contact support.
                              </p>
                              <p style="color:#9ca3af;font-size:12px;margin:0;">
                                © 2024 TurfBooking Platform. All rights reserved.<br>
                                This is an automated email, please do not reply directly.
                              </p>
                            </td>
                          </tr>
                          
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(
                playerName, turfName, turfAddress, sportName,
                bookingDate, startTime, endTime, totalAmount,
                transactionId, paymentMethod, bookingId
        );
    }
}
