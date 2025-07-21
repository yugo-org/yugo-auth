package com.yugo.auth.controller;

import com.yugo.auth.entity.enums.UserType;
import com.yugo.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.dto.request.DocumentVerificationRequest;
import com.yugo.auth.dto.response.DocumentVerificationResponse;
import com.yugo.auth.service.DocumentService;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final DocumentService verificationService;
    private final AuthService authService;



    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/document/verify")
    public ResponseEntity<DocumentVerificationResponse> verifyDocument(@Valid @RequestBody DocumentVerificationRequest request) {
        DocumentVerificationResponse response = verificationService.verifyDocument(request);
        return ResponseEntity.ok(response);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/activate")
    public ResponseEntity<Void> activateUser(@PathVariable UUID userId) {
        authService.activateUser(userId);
        return ResponseEntity.ok().build();
    }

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


}
