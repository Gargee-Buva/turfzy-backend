package com.turfbooking.service;

import com.turfbooking.dto.request.LocationRequest;
import com.turfbooking.dto.request.UpdateProfileRequest;
import com.turfbooking.dto.response.UserProfileResponse;
import com.turfbooking.entity.User;
import com.turfbooking.exception.BadRequestException;
import com.turfbooking.exception.ResourceNotFoundException;
import com.turfbooking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class PlayerService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(Integer userId) {
        User user = findUser(userId);
        return AuthService.toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Integer userId, UpdateProfileRequest request) {
        User user = findUser(userId);

        if (StringUtils.hasText(request.getUserName())) {
            user.setUserName(request.getUserName().trim());
        }

        if (StringUtils.hasText(request.getPhone())) {
            // Check uniqueness only if phone is changing
            if (!request.getPhone().equals(user.getPhone()) &&
                    userRepository.existsByPhone(request.getPhone())) {
                throw new BadRequestException("This phone number is already in use.");
            }
            user.setPhone(request.getPhone());
        }

        // Password change requires current password verification
        if (StringUtils.hasText(request.getNewPassword())) {
            if (!StringUtils.hasText(request.getOldPassword())) {
                throw new BadRequestException("Old password is required to set a new password.");
            }
            if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
                throw new BadRequestException("Old password is incorrect.");
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }

        userRepository.save(user);
        log.info("Profile updated for user: {}", user.getEmail());
        return AuthService.toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateLocation(Integer userId, LocationRequest request) {
        User user = findUser(userId);
        user.setLastLatitude(request.getLatitude());
        user.setLastLongitude(request.getLongitude());
        userRepository.save(user);
        log.info("Location updated for user {}: ({}, {})",
                user.getEmail(), request.getLatitude(), request.getLongitude());
        return AuthService.toProfileResponse(user);
    }

    private User findUser(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }
}
