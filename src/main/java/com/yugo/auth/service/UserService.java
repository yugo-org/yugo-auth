package com.yugo.auth.service;

import com.yugo.auth.entity.User;
import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.repository.UserRepository;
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
    public List<User> getAllUsers() {
        log.info("Fetching all users from the database");
        return userRepository.findAll();
    }

    @Transactional(readOnly = true)
    public User getUserById(UUID userId) {
        log.info("Fetching user with ID: {}", userId);
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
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



}
