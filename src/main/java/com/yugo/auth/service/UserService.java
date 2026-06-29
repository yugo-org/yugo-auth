package com.yugo.auth.service;

import com.yugo.auth.dto.request.AdminChangePasswordRequest;
import com.yugo.auth.dto.request.UpdateUserProfileRequest;
import com.yugo.auth.dto.request.UserFilterRequest;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.repository.UserRepository;
import com.yugo.auth.spec.UserSpecification;
import com.yugo.common.dto.auth.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(Pageable pageable, UserFilterRequest filter) {
        return userRepository.findAll(UserSpecification.withFilter(filter), pageable)
                .map(this::toListUserResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID userId) {
        log.info("Fetching user with ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        log.info("User found: {}", user.getFullName());
        return toDetailedUserResponse(user);

    }

    public void changeUserRole(UUID userId, String role) {

        if(role == null || role.isEmpty()) {
            throw new InvalidInputException("Role cannot be null");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getRole().toString().equalsIgnoreCase(role)) {
            throw new InvalidInputException("User already has this role");
        }

        user.setRole(Role.valueOf(role.toUpperCase()));
        userRepository.save(user);
    }

    @Transactional
    public UserResponse updateUserProfile(UUID userId, UpdateUserProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getFullName() != null) {
            String fullName = request.getFullName().trim();
            if (fullName.isEmpty()) {
                throw new InvalidInputException("Full name cannot be empty");
            }
            user.setFullName(fullName);
        }

        if (request.getEmail() != null) {
            String email = normalizeOptional(request.getEmail());
            if (email != null && userRepository.existsByEmail(email) && !Objects.equals(email, user.getEmail())) {
                throw new InvalidInputException("Email already registered");
            }
            user.setEmail(email);
            user.setEmailVerified(false);
        }

        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(normalizeOptional(request.getAvatarUrl()));
        }

        userRepository.save(user);
        return toDetailedUserResponse(user);
    }

    @Transactional
    public void adminChangeUserPassword(UUID userId, AdminChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }


    public void deleteUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        if (user.isActive()) {
            throw new InvalidInputException("Cannot delete an active user. Please deactivate the user first.");
        }

        userRepository.delete(user);
        log.info("User with ID: {} has been deleted successfully", userId);
    }

    public List<UserResponse> getUserDetails(List<UUID> userIds) {

        if (userIds == null || userIds.isEmpty()) {
            throw new InvalidInputException("User IDs cannot be null or empty");
        }

        List<User> users = userRepository.findAllById(userIds);
        if (users.isEmpty()) {
            throw new ResourceNotFoundException("No users found for the provided IDs");
        }

        return users.stream()
                .map(this::toListUserResponse)
                .toList();
    }

    private UserResponse toListUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole().toString())
                .userType(user.getUserType().toString())
                .kycStatus(user.getKycStatus() != null ? user.getKycStatus().name() : null)
                .phoneVerified(user.isPhoneVerified())
                .emailVerified(user.isEmailVerified())
                .isActive(user.isActive())
                .build();
    }

    private UserResponse toDetailedUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole().toString())
                .userType(user.getUserType().toString())
                .kycStatus(user.getKycStatus() != null ? user.getKycStatus().name() : null)
                .phoneVerified(user.isPhoneVerified())
                .emailVerified(user.isEmailVerified())
                .isActive(user.isActive())
                .createdAt(user.getCreatedAt())
                .failedVerificationAttempts(user.getFailedVerificationAttempts())
                .verificationLockUntil(user.getVerificationLockUntil())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    private String normalizeOptional(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
