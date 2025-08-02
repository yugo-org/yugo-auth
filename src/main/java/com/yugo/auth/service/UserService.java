package com.yugo.auth.service;

import com.yugo.auth.entity.User;
import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.repository.UserRepository;
import com.yugo.common.dto.auth.UserResponse;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        log.info("Fetching all users from the database");
        List<User> users = userRepository.findAll();
        if (users.isEmpty()) {
            log.warn("No users found in the database");
            return List.of(); // Return an empty list if no users are found
        } else {
            log.info("Found {} users in the database", users.size());
            return users.stream()
                    .map(user -> UserResponse.builder()
                            .id(user.getId())
                            .fullName(user.getFullName())
                            .phone(user.getPhone())
                            .role(user.getRole().toString())
                            .userType(user.getUserType().toString())
                            .userVerificationStatus(user.getVerificationStatus())
                            .isActive(user.isActive())
                            .build())
                    .toList();
        }


    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID userId) {
        log.info("Fetching user with ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        log.info("User found: {}", user.getFullName());
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole().toString())
                .userType(user.getUserType().toString())
                .userVerificationStatus(user.getVerificationStatus())
                .isActive(user.isActive())
                .build();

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
                .map(user -> UserResponse.builder()
                        .id(user.getId())
                        .fullName(user.getFullName())
                        .phone(user.getPhone())
                        .role(user.getRole().toString())
                        .userType(user.getUserType().toString())
                        .userVerificationStatus(user.getVerificationStatus())
                        .isActive(user.isActive())
                        .build())
                .toList();
    }
}
