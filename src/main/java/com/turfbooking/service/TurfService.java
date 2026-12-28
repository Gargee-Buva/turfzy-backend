package com.turfbooking.service;

import com.turfbooking.dto.response.TurfDetailResponse;
import com.turfbooking.dto.response.TurfImageResponse;
import com.turfbooking.dto.response.TurfSummaryResponse;
import com.turfbooking.entity.Turf;
import com.turfbooking.entity.TurfAvailability;
import com.turfbooking.entity.TurfImage;
import com.turfbooking.entity.User;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.TurfAvailabilityRepository;
import com.turfbooking.repository.TurfRepository;
import com.turfbooking.repository.UserRepository;
import com.turfbooking.util.GeoUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TurfService {

    private static final double DEFAULT_RADIUS_KM = 10.0;

    private final TurfRepository turfRepository;
    private final UserRepository userRepository;
    private final TurfAvailabilityRepository availabilityRepository;

    /**
     * Smart turf listing for the player home screen.
     *
     * Priority logic:
     * 1. If lat/lng provided as query params → use them (player just shared location)
     * 2. Else if sportId provided and no current location → check user's saved lastLocation
     * 3. If no location at all → return all turfs for that sport (or all turfs)
     *
     * @param sportId  Optional sport filter
     * @param lat      Optional current latitude from the app
     * @param lng      Optional current longitude from the app
     * @param radius   Search radius in km (defaults to 10km)
     * @param userId   Authenticated user ID (null if anonymous)
     */
    @Transactional(readOnly = true)
    public List<TurfSummaryResponse> getTurfsForPlayer(
            Integer sportId, Double lat, Double lng, Double radius, Integer userId) {

        double searchRadius = (radius != null) ? radius : DEFAULT_RADIUS_KM;

        // If no current location provided, try to use saved location
        if (lat == null || lng == null) {
            if (userId != null) {
                Optional<User> userOpt = userRepository.findById(userId);
                if (userOpt.isPresent()) {
                    User user = userOpt.get();
                    if (user.getLastLatitude() != null && user.getLastLongitude() != null) {
                        lat = user.getLastLatitude();
                        lng = user.getLastLongitude();
                        log.debug("Using saved location for user {}: ({}, {})", userId, lat, lng);
                    }
                }
            }
        }

        List<Turf> turfs;

        if (lat != null && lng != null) {
            // Location available — return nearby turfs
            final double finalLat = lat;
            final double finalLng = lng;

            if (sportId != null) {
                turfs = turfRepository.findBySportId(sportId);
            } else {
                turfs = turfRepository.findAll();
            }

            return turfs.stream()
                    .map(turf -> {
                        double dist = GeoUtils.haversine(
                                finalLat, finalLng,
                                turf.getLatitude().doubleValue(),
                                turf.getLongitude().doubleValue()
                        );
                        return toSummary(turf, dist);
                    })
                    .filter(t -> t.getDistanceKm() <= searchRadius)
                    .sorted(Comparator.comparingDouble(TurfSummaryResponse::getDistanceKm))
                    .collect(Collectors.toList());

        } else {
            // No location — return all turfs for sport (or all turfs)
            if (sportId != null) {
                turfs = turfRepository.findBySportId(sportId);
            } else {
                turfs = turfRepository.findAll();
            }

            return turfs.stream()
                    .map(turf -> toSummary(turf, null))
                    .collect(Collectors.toList());
        }
    }

    @Transactional(readOnly = true)
    public TurfDetailResponse getTurfById(Integer turfId) {
        Turf turf = turfRepository.findById(turfId)
                .orElseThrow(() -> new ResourceNotFoundException("Turf", "id", turfId));
        return toDetail(turf);
    }

    // =========================================================================
    // Mapping helpers
    // =========================================================================

    public static TurfSummaryResponse toSummary(Turf turf, Double distanceKm) {
        String primaryImage = turf.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .findFirst()
                .map(TurfImage::getImgUrl)
                .orElse(turf.getImages().isEmpty() ? null : turf.getImages().get(0).getImgUrl());

        List<String> sportNames = turf.getSports().stream()
                .map(s -> s.getSportName())
                .sorted()
                .collect(Collectors.toList());

        BigDecimal minPrice = turf.getAvailability().stream()
                .filter(a -> Boolean.TRUE.equals(a.getIsActive()))
                .map(TurfAvailability::getPricePerHour)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);

        return TurfSummaryResponse.builder()
                .turfId(turf.getTurfId())
                .turfName(turf.getTurfName())
                .address(turf.getAddress())
                .rating(turf.getRating())
                .latitude(turf.getLatitude())
                .longitude(turf.getLongitude())
                .distanceKm(distanceKm)
                .primaryImage(primaryImage)
                .sports(sportNames)
                .openingTime(turf.getOpeningTime() != null
                        ? turf.getOpeningTime().toString() : null)
                .closingTime(turf.getClosingTime() != null
                        ? turf.getClosingTime().toString() : null)
                .minPricePerHour(minPrice)
                .build();
    }

    private TurfDetailResponse toDetail(Turf turf) {
        List<String> imageUrls = turf.getImages().stream()
                .map(TurfImage::getImgUrl)
                .collect(Collectors.toList());

        String primaryImage = turf.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getIsPrimary()))
                .findFirst()
                .map(TurfImage::getImgUrl)
                .orElse(imageUrls.isEmpty() ? null : imageUrls.get(0));

        List<String> sportNames = turf.getSports().stream()
                .map(s -> s.getSportName())
                .sorted()
                .collect(Collectors.toList());

        List<TurfDetailResponse.AvailabilitySchedule> schedule = turf.getAvailability().stream()
                .map(a -> TurfDetailResponse.AvailabilitySchedule.builder()
                        .dayOfWeek(a.getDayOfWeek())
                        .openHour(a.getOpenHour())
                        .closeHour(a.getCloseHour())
                        .openTime(String.format("%02d:00", a.getOpenHour()))
                        .closeTime(String.format("%02d:00", a.getCloseHour()))
                        .pricePerHour(a.getPricePerHour())
                        .isActive(a.getIsActive())
                        .build())
                .collect(Collectors.toList());

        List<TurfImageResponse> images = turf.getImages().stream()
                .map(img -> TurfImageResponse.builder()
                        .id(img.getId())
                        .imgUrl(img.getImgUrl())
                        .isPrimary(img.getIsPrimary())
                        .build())
                .collect(Collectors.toList());

        return TurfDetailResponse.builder()
                .turfId(turf.getTurfId())
                .turfName(turf.getTurfName())
                .description(turf.getDescription())
                .address(turf.getAddress())
                .latitude(turf.getLatitude())
                .longitude(turf.getLongitude())
                .rating(turf.getRating())
                .openingTime(turf.getOpeningTime() != null
                        ? turf.getOpeningTime().toString() : null)
                .closingTime(turf.getClosingTime() != null
                        ? turf.getClosingTime().toString() : null)
                .imageUrls(imageUrls)
                .images(images)
                .primaryImage(primaryImage)
                .sports(sportNames)
                .ownerName(turf.getOwner().getUserName())
                .availabilitySchedule(schedule)
                .build();
    }
}
