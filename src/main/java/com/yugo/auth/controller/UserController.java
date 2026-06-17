package com.yugo.auth.controller;

import com.yugo.auth.service.AuthService;
import com.yugo.auth.service.UserService;
import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.enums.Role;
import com.yugo.common.enums.UserType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.service.DocumentService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users (Internal)", description = "Internal service-to-service user lookup endpoints")
public class UserController {

    private final DocumentService verificationService;
    private final AuthService authService;
    private final UserService userService;

    @Operation(hidden = true)
    @GetMapping("/{userId}/validate")
    public ResponseEntity<Boolean> validateUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(authService.isUserActive(userId));
    }

    @Operation(hidden = true)
    @GetMapping("/{userId}/type")
    public ResponseEntity<UserType> getUserType(
            @PathVariable UUID userId,
            @RequestHeader("Authorization") String token) {
        return ResponseEntity.ok(authService.getUserTypeFor(userId));
    }

    @Operation(hidden = true)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @Operation(hidden = true)
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {
        return ResponseEntity.ok(userService.getUserById(userId));
    }

    @Operation(hidden = true)
    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID userId) {
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @Operation(hidden = true)
    @GetMapping("/ids")
    public List<UserResponse> getUserDetails(@RequestParam("userIds") List<UUID> userIds) {
        return userService.getUserDetails(userIds);
    }

    @Operation(hidden = true)
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/role")
    public ResponseEntity<Void> changeUserRole(@PathVariable UUID userId, @RequestParam Role role) {
        userService.changeUserRole(userId, role.toString().toUpperCase());
        return ResponseEntity.ok().build();
    }

    @Operation(hidden = true)
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/active")
    public ResponseEntity<Void> changeActiveStatus(@PathVariable UUID userId, @RequestParam boolean active) {
        authService.changeUserActivateStatus(userId, active);
        return ResponseEntity.ok().build();
    }
}
