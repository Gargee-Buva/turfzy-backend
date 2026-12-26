package com.turfbooking.service;

import com.turfbooking.dto.request.*;
import com.turfbooking.dto.response.*;
import com.turfbooking.entity.*;
import com.turfbooking.enums.BookingStatus;
import com.turfbooking.enums.Role;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.exception.UnauthorizedException;
import com.turfbooking.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OwnerService {

    private final TurfRepository turfRepository;
    private final UserRepository userRepository;
    private final SportRepository sportRepository;
    private final TurfImageRepository turfImageRepository;
    private final TurfAvailabilityRepository availabilityRepository;
    private final SlotBlockRepository slotBlockRepository;
    private final BookingRepository bookingRepository;
    private final ReviewRepository reviewRepository;
    private final TurfService turfService;
    private final BookingService bookingService;
    private final EmailService emailService;

    // =========================================================================
    // TURF MANAGEMENT
    // =========================================================================

    /**
     * Owner adds a new turf with profile photo, additional photos, sports, and differential pricing/schedule.
     */
    @Transactional
    public TurfDetailResponse addTurf(Integer ownerId, TurfCreateRequest request) {
        User owner = getVerifiedOwner(ownerId);

        // Fetch sports
        Set<Sport> sports = new HashSet<>();
        for (Integer sportId : request.getSportIds()) {
            Sport sport = sportRepository.findById(sportId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sport", "id", sportId));
            sports.add(sport);
        }

        Turf turf = Turf.builder()
                .owner(owner)
                .turfName(request.getTurfName().trim())
                .description(request.getDescription().trim())
                .address(request.getAddress().trim())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .openingTime(request.getOpeningTime())
                .closingTime(request.getClosingTime())
                .sports(sports)
                .rating(BigDecimal.ZERO)
                .build();

        // Add profile photo (primary)
        TurfImage profilePhoto = TurfImage.builder()
                .turf(turf)
                .imgUrl(request.getProfilePhotoUrl().trim())
                .isPrimary(true)
                .build();
        turf.getImages().add(profilePhoto);

        // Add additional photos
        if (request.getAdditionalPhotoUrls() != null) {
            for (String photoUrl : request.getAdditionalPhotoUrls()) {
                if (photoUrl != null && !photoUrl.isBlank()) {
                    turf.getImages().add(TurfImage.builder()
                            .turf(turf)
                            .imgUrl(photoUrl.trim())
                            .isPrimary(false)
                            .build());
                }
            }
        }

        // Add availability schedule & differential pricing
        if (request.getAvailability() != null && !request.getAvailability().isEmpty()) {
            for (TurfAvailabilityRequest avReq : request.getAvailability()) {
                TurfAvailability availability = TurfAvailability.builder()
                        .turf(turf)
                        .dayOfWeek(avReq.getDayOfWeek().toUpperCase().trim())
                        .openHour(avReq.getOpenHour())
                        .closeHour(avReq.getCloseHour())
                        .pricePerHour(avReq.getPricePerHour())
                        .isActive(avReq.getIsActive() != null ? avReq.getIsActive() : true)
                        .build();
                turf.getAvailability().add(availability);
            }
        } else {
            // Default 7 days availability based on opening/closing time if not provided
            String[] days = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"};
            int openHour = request.getOpeningTime().getHour();
            int closeHour = request.getClosingTime().getHour();
            for (String day : days) {
                TurfAvailability availability = TurfAvailability.builder()
                        .turf(turf)
                        .dayOfWeek(day)
                        .openHour(openHour)
                        .closeHour(closeHour)
                        .pricePerHour(new BigDecimal("500.00")) // default fallback rate
                        .isActive(true)
                        .build();
                turf.getAvailability().add(availability);
            }
        }

        turfRepository.save(turf);
        log.info("Turf '{}' created by owner {}", turf.getTurfName(), owner.getEmail());

        return turfService.getTurfById(turf.getTurfId());
    }

    /**
     * Get all turfs belonging to this owner.
     */
    @Transactional(readOnly = true)
    public List<TurfSummaryResponse> getOwnerTurfs(Integer ownerId) {
        getVerifiedOwner(ownerId);
        List<Turf> turfs = turfRepository.findByOwnerUserId(ownerId);
        return turfs.stream()
                .map(t -> TurfService.toSummary(t, null))
                .collect(Collectors.toList());
    }

    /**
     * Update turf details.
     */
    @Transactional
    public TurfDetailResponse updateTurf(Integer ownerId, Integer turfId, TurfUpdateRequest request) {
        Turf turf = getOwnerTurf(ownerId, turfId);

        if (request.getTurfName() != null && !request.getTurfName().isBlank()) {
            turf.setTurfName(request.getTurfName().trim());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            turf.setDescription(request.getDescription().trim());
        }
        if (request.getAddress() != null && !request.getAddress().isBlank()) {
            turf.setAddress(request.getAddress().trim());
        }
        if (request.getLatitude() != null) {
            turf.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            turf.setLongitude(request.getLongitude());
        }
        if (request.getOpeningTime() != null) {
            turf.setOpeningTime(request.getOpeningTime());
        }
        if (request.getClosingTime() != null) {
            turf.setClosingTime(request.getClosingTime());
        }
        if (request.getSportIds() != null && !request.getSportIds().isEmpty()) {
            Set<Sport> sports = new HashSet<>();
            for (Integer sportId : request.getSportIds()) {
                Sport sport = sportRepository.findById(sportId)
                        .orElseThrow(() -> new ResourceNotFoundException("Sport", "id", sportId));
                sports.add(sport);
            }
            turf.setSports(sports);
        }

        turfRepository.save(turf);
        log.info("Turf {} updated by owner {}", turfId, ownerId);
        return turfService.getTurfById(turfId);
    }

    /**
     * Delete turf by owner.
     */
    @Transactional
    public void deleteTurf(Integer ownerId, Integer turfId) {
        Turf turf = getOwnerTurf(ownerId, turfId);
        turfRepository.delete(turf);
        log.info("Turf {} deleted by owner {}", turfId, ownerId);
    }

    // =========================================================================
    // PHOTO / IMAGE MANAGEMENT
    // =========================================================================

    /**
     * Add photo to turf (optionally marked as primary).
     */
    @Transactional
    public TurfDetailResponse addTurfImage(Integer ownerId, Integer turfId, TurfImageRequest request) {
        Turf turf = getOwnerTurf(ownerId, turfId);

        if (Boolean.TRUE.equals(request.getIsPrimary())) {
            // Unset current primary image
            turf.getImages().forEach(img -> img.setIsPrimary(false));
        }

        TurfImage newImage = TurfImage.builder()
                .turf(turf)
                .imgUrl(request.getImgUrl().trim())
                .isPrimary(request.getIsPrimary() != null && request.getIsPrimary())
                .build();

        turf.getImages().add(newImage);
        turfRepository.save(turf);
        return turfService.getTurfById(turfId);
    }

    /**
     * Set a photo as primary profile photo.
     */
    @Transactional
    public TurfDetailResponse setPrimaryImage(Integer ownerId, Integer turfId, Integer imageId) {
        Turf turf = getOwnerTurf(ownerId, turfId);
        TurfImage targetImage = turf.getImages().stream()
                .filter(img -> img.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image", "id", imageId));

        turf.getImages().forEach(img -> img.setIsPrimary(false));
        targetImage.setIsPrimary(true);
        turfRepository.save(turf);
        return turfService.getTurfById(turfId);
    }

    /**
     * Delete an image from turf.
     */
    @Transactional
    public TurfDetailResponse deleteTurfImage(Integer ownerId, Integer turfId, Integer imageId) {
        Turf turf = getOwnerTurf(ownerId, turfId);
        TurfImage targetImage = turf.getImages().stream()
                .filter(img -> img.getId().equals(imageId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Image", "id", imageId));

        boolean wasPrimary = Boolean.TRUE.equals(targetImage.getIsPrimary());
        turf.getImages().remove(targetImage);

        // If removed image was primary and others exist, set first as primary
        if (wasPrimary && !turf.getImages().isEmpty()) {
            turf.getImages().get(0).setIsPrimary(true);
        }

        turfRepository.save(turf);
        return turfService.getTurfById(turfId);
    }

    // =========================================================================
    // PRICING & AVAILABILITY PER TURF
    // =========================================================================

    /**
     * Update or add day-wise pricing/availability for a turf.
     */
    @Transactional
    public TurfDetailResponse updateAvailabilityPricing(
            Integer ownerId, Integer turfId, List<TurfAvailabilityRequest> requests) {
        Turf turf = getOwnerTurf(ownerId, turfId);

        for (TurfAvailabilityRequest req : requests) {
            String day = req.getDayOfWeek().toUpperCase().trim();
            Optional<TurfAvailability> existingOpt = turf.getAvailability().stream()
                    .filter(a -> a.getDayOfWeek().equalsIgnoreCase(day))
                    .findFirst();

            if (existingOpt.isPresent()) {
                TurfAvailability existing = existingOpt.get();
                existing.setOpenHour(req.getOpenHour());
                existing.setCloseHour(req.getCloseHour());
                existing.setPricePerHour(req.getPricePerHour());
                if (req.getIsActive() != null) {
                    existing.setIsActive(req.getIsActive());
                }
            } else {
                TurfAvailability newAv = TurfAvailability.builder()
                        .turf(turf)
                        .dayOfWeek(day)
                        .openHour(req.getOpenHour())
                        .closeHour(req.getCloseHour())
                        .pricePerHour(req.getPricePerHour())
                        .isActive(req.getIsActive() != null ? req.getIsActive() : true)
                        .build();
                turf.getAvailability().add(newAv);
            }
        }

        turfRepository.save(turf);
        return turfService.getTurfById(turfId);
    }

    // =========================================================================
    // SLOT BLOCKING (HOUR OR FULL DAY)
    // =========================================================================

    /**
     * Block a particular slot or full day.
     */
    @Transactional
    public SlotBlockResponse blockSlot(Integer ownerId, SlotBlockRequest request) {
        Turf turf = getOwnerTurf(ownerId, request.getTurfId());

        int startHour;
        int endHour;

        if (Boolean.TRUE.equals(request.getBlockFullDay())) {
            // Full day block based on turf opening/closing hours or 0-24
            startHour = 0;
            endHour = 24;
            if (endHour == 0) endHour = 24;
        } else {
            if (request.getStartHour() == null || request.getEndHour() == null) {
                throw new BadRequestException("startHour and endHour are required when blockFullDay is false.");
            }
            if (request.getStartHour() >= request.getEndHour()) {
                throw new BadRequestException("startHour must be before endHour.");
            }
            if (request.getStartHour() < 0 || request.getEndHour() > 24) {
                throw new BadRequestException("Hours must be between 0 and 24.");
            }
            startHour = request.getStartHour();
            endHour = request.getEndHour();
        }

        // Check if there are active bookings in this slot range
        boolean hasBookingOverlap = bookingRepository.existsOverlappingBooking(
                turf.getTurfId(), request.getDate(), startHour, endHour);
        if (hasBookingOverlap) {
            throw new BadRequestException("Cannot block slots because there are already active bookings in this time range. Cancel or reschedule them first.");
        }

        SlotBlock block = SlotBlock.builder()
                .turf(turf)
                .date(request.getDate())
                .startHour(startHour)
                .endHour(endHour)
                .reason(request.getReason().trim())
                .build();

        slotBlockRepository.save(block);
        log.info("Slots blocked for turf {} on {}: {}:00 to {}:00 (Reason: {})",
                turf.getTurfId(), request.getDate(), startHour, endHour, request.getReason());

        return toSlotBlockResponse(block);
    }

    /**
     * List all blocked slots for a turf.
     */
    @Transactional(readOnly = true)
    public List<SlotBlockResponse> getBlockedSlots(Integer ownerId, Integer turfId, LocalDate date) {
        getOwnerTurf(ownerId, turfId);
        List<SlotBlock> blocks;
        if (date != null) {
            blocks = slotBlockRepository.findByTurfTurfIdAndDate(turfId, date);
        } else {
            blocks = slotBlockRepository.findByTurfTurfId(turfId);
        }
        return blocks.stream()
                .map(this::toSlotBlockResponse)
                .collect(Collectors.toList());
    }

    /**
     * Remove / unblock a slot.
     */
    @Transactional
    public void unblockSlot(Integer ownerId, Integer blockId) {
        SlotBlock block = slotBlockRepository.findById(blockId)
                .orElseThrow(() -> new ResourceNotFoundException("SlotBlock", "id", blockId));
        // Verify ownership
        getOwnerTurf(ownerId, block.getTurf().getTurfId());
        slotBlockRepository.delete(block);
        log.info("Slot block {} removed by owner {}", blockId, ownerId);
    }

    // =========================================================================
    // OWNER BOOKING MANAGEMENT
    // =========================================================================

    /**
     * Get bookings for owner's turf(s).
     */
    @Transactional(readOnly = true)
    public List<BookingResponse> getOwnerBookings(Integer ownerId, Integer turfId) {
        getVerifiedOwner(ownerId);
        List<Booking> bookings;
        if (turfId != null) {
            getOwnerTurf(ownerId, turfId);
            bookings = bookingRepository.findByTurfTurfIdAndTurfOwnerUserIdOrderByCreatedAtDesc(turfId, ownerId);
        } else {
            bookings = bookingRepository.findByTurfOwnerUserIdOrderByCreatedAtDesc(ownerId);
        }
        return bookings.stream()
                .map(bookingService::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Owner cancels a booking for their turf.
     */
    @Transactional
    public BookingResponse cancelBookingAsOwner(Integer ownerId, Integer bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", "id", bookingId));

        if (!booking.getTurf().getOwner().getUserId().equals(ownerId)) {
            throw new UnauthorizedException("You do not own the turf associated with this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("This booking is already cancelled.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        log.info("Booking {} cancelled by turf owner {} (Reason: {})", bookingId, ownerId, reason);
        emailService.sendCancellationNotification(booking, "the turf owner", reason);

        return bookingService.toResponse(booking);
    }

    // =========================================================================
    // DASHBOARD STATS
    // =========================================================================

    @Transactional(readOnly = true)
    public OwnerDashboardResponse getDashboardStats(Integer ownerId) {
        getVerifiedOwner(ownerId);
        List<Turf> turfs = turfRepository.findByOwnerUserId(ownerId);
        int totalTurfs = turfs.size();
        long totalBookings = bookingRepository.findByTurfOwnerUserIdOrderByCreatedAtDesc(ownerId).size();
        long pending = bookingRepository.countByOwnerAndStatus(ownerId, BookingStatus.PENDING);
        long confirmed = bookingRepository.countByOwnerAndStatus(ownerId, BookingStatus.CONFIRMED);
        long cancelled = bookingRepository.countByOwnerAndStatus(ownerId, BookingStatus.CANCELLED);
        BigDecimal revenue = bookingRepository.sumRevenueByOwner(ownerId);
        BigDecimal avgRating = reviewRepository.averageRatingByOwner(ownerId);
        long totalReviews = reviewRepository.countByOwnerId(ownerId);

        return OwnerDashboardResponse.builder()
                .totalTurfs(totalTurfs)
                .totalBookings(totalBookings)
                .pendingBookings(pending)
                .confirmedBookings(confirmed)
                .cancelledBookings(cancelled)
                .totalRevenue(revenue)
                .averageRating(avgRating)
                .totalReviews(totalReviews)
                .build();
    }

    // =========================================================================
    // PROFILE PHOTO
    // =========================================================================

    @Transactional
    public void updateProfilePhoto(Integer userId, String photoUrl) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        user.setProfilePhotoUrl(photoUrl);
        userRepository.save(user);
    }

    // =========================================================================
    // OWNER REVIEWS
    // =========================================================================

    /**
     * View all reviews for owner's turfs.
     */
    @Transactional(readOnly = true)
    public List<ReviewResponse> getOwnerReviews(Integer ownerId, Integer turfId) {
        getVerifiedOwner(ownerId);
        List<Review> reviews;
        if (turfId != null) {
            getOwnerTurf(ownerId, turfId);
            reviews = reviewRepository.findByTurfTurfIdOrderByCreatedAtDesc(turfId);
        } else {
            reviews = reviewRepository.findByTurfOwnerUserIdOrderByCreatedAtDesc(ownerId);
        }

        return reviews.stream()
                .map(r -> ReviewResponse.builder()
                        .reviewId(r.getId())
                        .turfId(r.getTurf().getTurfId())
                        .bookingId(r.getBooking().getId())
                        .userName(r.getUser().getUserName())
                        .rating(r.getRating())
                        .comment(r.getComment())
                        .createdAt(r.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private User getVerifiedOwner(Integer ownerId) {
        User user = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", ownerId));
        if (user.getRole() != Role.OWNER) {
            throw new UnauthorizedException("Only users with role OWNER can perform this action.");
        }
        return user;
    }

    private Turf getOwnerTurf(Integer ownerId, Integer turfId) {
        getVerifiedOwner(ownerId);
        Turf turf = turfRepository.findById(turfId)
                .orElseThrow(() -> new ResourceNotFoundException("Turf", "id", turfId));

        if (!turf.getOwner().getUserId().equals(ownerId)) {
            throw new UnauthorizedException("You do not have permission to manage this turf.");
        }
        return turf;
    }

    private SlotBlockResponse toSlotBlockResponse(SlotBlock block) {
        return SlotBlockResponse.builder()
                .id(block.getId())
                .turfId(block.getTurf().getTurfId())
                .turfName(block.getTurf().getTurfName())
                .date(block.getDate())
                .startHour(block.getStartHour())
                .endHour(block.getEndHour())
                .startTime(String.format("%02d:00", block.getStartHour()))
                .endTime(String.format("%02d:00", block.getEndHour()))
                .reason(block.getReason())
                .build();
    }
}
