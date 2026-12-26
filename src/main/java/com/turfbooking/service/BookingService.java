package com.turfbooking.service;

import com.turfbooking.dto.request.BookingRequest;
import com.turfbooking.dto.response.BookingResponse;
import com.turfbooking.dto.response.PaymentResponse;
import com.turfbooking.entity.*;
import com.turfbooking.enums.BookingStatus;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.exception.UnauthorizedException;
import com.turfbooking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final TurfRepository turfRepository;
    private final UserRepository userRepository;
    private final SportRepository sportRepository;
    private final TurfAvailabilityRepository availabilityRepository;
    private final SlotBlockRepository slotBlockRepository;
    private final EmailService emailService;

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    /** Unpaid (PENDING) bookings release their slot after this many minutes. */
    private static final long PENDING_EXPIRY_MINUTES = 10;

    public static LocalDateTime nowIst() {
        return LocalDateTime.now(IST);
    }

    /** Releases slots held by bookings that were never paid for. */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void expireUnpaidBookings() {
        List<Booking> stale = bookingRepository.findByStatusAndCreatedAtBefore(
                BookingStatus.PENDING, nowIst().minusMinutes(PENDING_EXPIRY_MINUTES));
        for (Booking b : stale) {
            b.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(b);
            log.info("Booking {} auto-cancelled (payment not completed in {} min)", b.getId(), PENDING_EXPIRY_MINUTES);
        }
    }

    /**
     * Creates a new PENDING booking after validating slot availability.
     * The booking becomes CONFIRMED only after payment is made.
     */
    @Transactional
    public BookingResponse createBooking(Integer userId, BookingRequest request) {
        // Validate start < end
        if (request.getStartHour() >= request.getEndHour()) {
            throw new BadRequestException("Start hour must be before end hour.");
        }

        // Cannot book a slot that has already started / passed (IST)
        LocalDateTime slotStart = request.getBookingDate().atTime(request.getStartHour(), 0);
        if (!slotStart.isAfter(nowIst())) {
            throw new BadRequestException("Cannot book a time slot that has already started or passed.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Turf turf = turfRepository.findByIdForUpdate(request.getTurfId())
                .orElseThrow(() -> new ResourceNotFoundException("Turf", "id", request.getTurfId()));

        Sport sport = sportRepository.findById(request.getSportId())
                .orElseThrow(() -> new ResourceNotFoundException("Sport", "id", request.getSportId()));

        // Verify turf supports this sport
        boolean turfSupportsSport = turf.getSports().stream()
                .anyMatch(s -> s.getSportId().equals(request.getSportId()));
        if (!turfSupportsSport) {
            throw new BadRequestException("This turf does not support " + sport.getSportName() + ".");
        }

        // Get day availability
        String dayOfWeek = request.getBookingDate().getDayOfWeek().name();
        var availabilityOpt = availabilityRepository
                .findByTurfTurfIdAndDayOfWeekAndIsActiveTrue(request.getTurfId(), dayOfWeek);
        if (availabilityOpt.isEmpty()) {
            throw new BadRequestException("This turf is not available on " + dayOfWeek + ".");
        }

        var availability = availabilityOpt.get();

        // Validate hours are within turf open/close hours
        if (request.getStartHour() < availability.getOpenHour() ||
                request.getEndHour() > availability.getCloseHour()) {
            throw new BadRequestException(String.format(
                    "Requested time is outside turf hours (%02d:00 - %02d:00).",
                    availability.getOpenHour(), availability.getCloseHour()));
        }

        // Check for overlapping bookings
        boolean overlapBooking = bookingRepository.existsOverlappingBooking(
                request.getTurfId(), request.getBookingDate(),
                request.getStartHour(), request.getEndHour());
        if (overlapBooking) {
            throw new BadRequestException("One or more selected slots are already booked. Please choose different slots.");
        }

        // Check for slot blocks
        boolean overlapBlock = slotBlockRepository.existsOverlappingBlock(
                request.getTurfId(), request.getBookingDate(),
                request.getStartHour(), request.getEndHour());
        if (overlapBlock) {
            throw new BadRequestException("One or more selected slots are blocked by the turf owner.");
        }

        // Calculate total amount
        int hours = request.getEndHour() - request.getStartHour();
        BigDecimal totalAmount = availability.getPricePerHour()
                .multiply(BigDecimal.valueOf(hours));

        Booking booking = Booking.builder()
                .user(user)
                .turf(turf)
                .sport(sport)
                .bookingDate(request.getBookingDate())
                .startHour(request.getStartHour())
                .endHour(request.getEndHour())
                .pricePerHour(availability.getPricePerHour())
                .totalAmount(totalAmount)
                .status(BookingStatus.PENDING)
                .build();

        bookingRepository.save(booking);
        log.info("Booking created (PENDING): id={}, user={}, turf={}, date={}, {}:00-{}:00",
                booking.getId(), userId, turf.getTurfId(),
                request.getBookingDate(), request.getStartHour(), request.getEndHour());

        return toResponse(booking);
    }

    /**
     * Returns the authenticated player's booking history (newest first).
     */
    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Integer userId) {
        return bookingRepository.findByUserUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Player cancels their own booking.
     * Only PENDING or CONFIRMED bookings can be cancelled.
     */
    @Transactional
    public BookingResponse cancelBooking(Integer userId, Integer bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        // Ownership check
        if (!booking.getUser().getUserId().equals(userId)) {
            throw new UnauthorizedException("You can only cancel your own bookings.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("This booking is already cancelled.");
        }

        if (!booking.getBookingDate().atTime(booking.getStartHour(), 0).isAfter(nowIst())) {
            throw new BadRequestException("Bookings that have already started or passed cannot be cancelled.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        log.info("Booking {} cancelled by player {}", bookingId, userId);
        emailService.sendCancellationNotification(booking, "the player", "Cancelled by player");

        return toResponse(booking);
    }

    // =========================================================================
    // Mapping helper — used by BookingService and PaymentService
    // =========================================================================

    public BookingResponse toResponse(Booking booking) {
        Turf turf = booking.getTurf();

        String primaryImage = turf.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .findFirst()
                .map(img -> img.getImgUrl())
                .orElse(turf.getImages().isEmpty() ? null : turf.getImages().get(0).getImgUrl());

        PaymentResponse paymentResponse = null;
        if (booking.getPayment() != null) {
            Payment p = booking.getPayment();
            paymentResponse = PaymentResponse.builder()
                    .paymentId(p.getId())
                    .bookingId(booking.getId())
                    .amount(p.getAmount())
                    .paymentMethod(p.getPaymentMethod())
                    .transactionId(p.getTransactionId())
                    .status(p.getStatus().name())
                    .createdAt(p.getCreatedAt())
                    .build();
        }

        return BookingResponse.builder()
                .bookingId(booking.getId())
                .playerName(booking.getUser().getUserName())
                .playerPhone(booking.getUser().getPhone())
                .playerEmail(booking.getUser().getEmail())
                .turfId(turf.getTurfId())
                .turfName(turf.getTurfName())
                .turfAddress(turf.getAddress())
                .primaryImage(primaryImage)
                .sportName(booking.getSport() != null ? booking.getSport().getSportName() : null)
                .bookingDate(booking.getBookingDate())
                .startHour(booking.getStartHour())
                .endHour(booking.getEndHour())
                .startTime(String.format("%02d:00", booking.getStartHour()))
                .endTime(String.format("%02d:00", booking.getEndHour()))
                .pricePerHour(booking.getPricePerHour())
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus().name())
                .payment(paymentResponse)
                .createdAt(booking.getCreatedAt())
                .build();
    }
}
