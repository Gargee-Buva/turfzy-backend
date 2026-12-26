package com.turfbooking.service;

import com.turfbooking.dto.request.ReviewRequest;
import com.turfbooking.dto.response.ReviewResponse;
import com.turfbooking.entity.Booking;
import com.turfbooking.entity.Review;
import com.turfbooking.entity.Turf;
import com.turfbooking.entity.User;
import com.turfbooking.enums.BookingStatus;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.exception.UnauthorizedException;
import com.turfbooking.repository.BookingRepository;
import com.turfbooking.repository.ReviewRepository;
import com.turfbooking.repository.TurfRepository;
import com.turfbooking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final TurfRepository turfRepository;
    private final UserRepository userRepository;

    /**
     * Submit a review for a completed booking.
     * Rules:
     * - Booking must be CONFIRMED.
     * - Booking must belong to the authenticated user.
     * - Only one review per booking (enforced by DB unique constraint + check here).
     */
    @Transactional
    public ReviewResponse submitReview(Integer userId, ReviewRequest request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", request.getBookingId()));

        // Ownership check
        if (!booking.getUser().getUserId().equals(userId)) {
            throw new UnauthorizedException("You can only review your own bookings.");
        }

        // Must be a confirmed booking
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Reviews can only be submitted for confirmed bookings.");
        }

        // Review allowed only once the booked slot is over
        if (booking.getBookingDate().atTime(booking.getEndHour() % 24, 0).plusDays(booking.getEndHour() == 24 ? 1 : 0)
                .isAfter(BookingService.nowIst())) {
            throw new BadRequestException("You can review a turf only after your booked slot is over.");
        }

        // Duplicate check
        if (reviewRepository.existsByBookingId(request.getBookingId())) {
            throw new BadRequestException("You have already submitted a review for this booking.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Turf turf = booking.getTurf();

        Review review = Review.builder()
                .user(user)
                .turf(turf)
                .booking(booking)
                .rating(request.getRating())
                .comment(request.getComment().trim())
                .build();

        reviewRepository.save(review);
        log.info("Review submitted: bookingId={}, turfId={}, rating={}",
                request.getBookingId(), turf.getTurfId(), request.getRating());

        // Recalculate turf average rating
        updateTurfRating(turf);

        return toResponse(review);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getTurfReviews(Integer turfId) {
        if (!turfRepository.existsById(turfId)) {
            throw new ResourceNotFoundException("Turf", "id", turfId);
        }
        return reviewRepository.findByTurfTurfIdOrderByCreatedAtDesc(turfId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    private void updateTurfRating(Turf turf) {
        BigDecimal avgRating = reviewRepository.calculateAverageRating(turf.getTurfId());
        // Round to 1 decimal place
        turf.setRating(avgRating.setScale(1, RoundingMode.HALF_UP));
        turfRepository.save(turf);
    }

    private ReviewResponse toResponse(Review review) {
        return ReviewResponse.builder()
                .reviewId(review.getId())
                .turfId(review.getTurf().getTurfId())
                .bookingId(review.getBooking().getId())
                .userName(review.getUser().getUserName())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .build();
    }
}
