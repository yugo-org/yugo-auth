package com.yugo.auth.controller;

import com.yugo.auth.dto.request.VerificationSubmissionDto;
import com.yugo.auth.dto.response.VerificationRequestResponse;
import com.yugo.auth.service.VerificationService;
import com.yugo.common.dto.auth.verification.VerificationRequestDto;
import com.yugo.common.dto.auth.verification.VerificationReviewDto;
import com.yugo.common.dto.auth.verification.VerificationReviewResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/verification")
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    // User submits a verification request
    @PostMapping("/request")
    public ResponseEntity<VerificationRequestResponse> submitVerificationRequest(
         @Valid @RequestBody VerificationSubmissionDto request) {
        return ResponseEntity.ok(verificationService.submitVerificationRequest(request));
    }

    // Admin reviews verification request
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{requestId}/review")
    public ResponseEntity<VerificationReviewResponse> reviewVerificationRequest(
            @PathVariable UUID requestId,
            @RequestBody VerificationReviewDto review) {
        return ResponseEntity.ok(verificationService.reviewVerificationRequest(requestId, review));
    }

    // Get user's verification requests
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<VerificationRequestDto>> getUserVerificationRequests(
            @PathVariable UUID userId) {
        return ResponseEntity.ok(verificationService.getUserVerificationRequests(userId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/requests")
    public ResponseEntity<List<VerificationRequestDto>> getAllVerificationRequests() {
        return ResponseEntity.ok(verificationService.getAllVerificationRequests());
    }
}