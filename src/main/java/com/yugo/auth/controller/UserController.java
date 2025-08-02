package com.yugo.auth.controller;

import com.yugo.auth.service.AuthService;
import com.yugo.auth.service.UserService;
import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.enums.Role;
import com.yugo.common.enums.UserType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.service.DocumentService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final DocumentService verificationService;
    private final AuthService authService;
    private final UserService userService;


    @GetMapping("/{userId}/validate")
    public ResponseEntity<Boolean> validateUser(@PathVariable UUID userId) {
        boolean existsAndActive = authService.isUserActive(userId);
        return ResponseEntity.ok(existsAndActive);
    }

    @GetMapping("/{userId}/type")
    public ResponseEntity<UserType> getUserType(
            @PathVariable UUID userId,
            @RequestHeader("Authorization") String token
    ) {
        // validate token or extract user info here...
        // then return userType
        UserType userType = authService.getUserTypeFor(userId);
        return ResponseEntity.ok(userType);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {

        return ResponseEntity.ok(userService.getUserById(userId));
    }


    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID userId) {
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ids")
    public List<UserResponse> getUserDetails(@RequestParam("userIds") List<UUID> userIds) {
        return userService.getUserDetails(userIds);
    }


//    @PreAuthorize("hasRole('ADMIN')")
//    @PostMapping("/document/verify")
//    public ResponseEntity<DocumentVerificationResponse> verifyDocument(@Valid @RequestBody DocumentVerificationRequest request) {
//        DocumentVerificationResponse response = verificationService.verifyDocument(request);
//        return ResponseEntity.ok(response);
//    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/role")
    public ResponseEntity<Void> changeUserRole(@PathVariable UUID userId, @RequestParam Role role) {
        userService.changeUserRole(userId, role.toString().toUpperCase());
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/active")
    public ResponseEntity<Void> changeActiveStatus(@PathVariable UUID userId, @RequestParam boolean active) {
        authService.changeUserActivateStatus(userId, active);
        return ResponseEntity.ok().build();
    }





}
