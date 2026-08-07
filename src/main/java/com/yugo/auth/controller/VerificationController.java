package com.yugo.auth.controller;

import com.yugo.auth.dto.request.VerificationSubmissionDto;
import com.yugo.auth.dto.response.VerificationRequestResponse;
import com.yugo.auth.security.UserPrincipal;
import com.yugo.auth.service.VerificationService;
import com.yugo.common.dto.auth.verification.VerificationRequestDto;
import com.yugo.common.dto.auth.verification.VerificationReviewDto;
import com.yugo.common.dto.auth.verification.VerificationReviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/verification")
@RequiredArgsConstructor
@Tag(name = "Verification", description = "KYC document verification requests")
public class VerificationController {

    private final VerificationService verificationService;

    @Operation(
        summary = "Submit verification request",
        description = "Passenger submits a KYC verification request with documents. Required for accessing certain features (e.g. student discount).",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "Verification request submitted")
    @PostMapping("/request")
    public ResponseEntity<VerificationRequestResponse> submitVerificationRequest(
         @Valid @RequestBody VerificationSubmissionDto request) {
        return ResponseEntity.ok(verificationService.submitVerificationRequest(request));
    }

    @Operation(
        summary = "Review a verification request",
        description = "Admin approves or rejects a KYC document submission. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{requestId}/review")
    public ResponseEntity<VerificationReviewResponse> reviewVerificationRequest(
            @PathVariable UUID requestId,
            @RequestBody VerificationReviewDto review,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(verificationService.reviewVerificationRequest(requestId, review, principal.getId()));
    }

    @Operation(
        summary = "Get a verification request by id",
        description = "Returns one KYC request with its document photo URLs. The owner sees their own request; ADMIN sees any.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "Verification request")
    @GetMapping("/request/{requestId}")
    public ResponseEntity<VerificationRequestDto> getVerificationRequest(
            @PathVariable UUID requestId,
            @RequestHeader("X-User-Id") UUID callerId,
            @RequestHeader("X-User-Role") String role) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
        return ResponseEntity.ok(verificationService.getVerificationRequest(requestId, callerId, isAdmin));
    }

    @Operation(hidden = true)
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<VerificationRequestDto>> getUserVerificationRequests(
            @PathVariable UUID userId) {
        return ResponseEntity.ok(verificationService.getUserVerificationRequests(userId));
    }

    @Operation(
        summary = "List all verification requests",
        description = "Returns all pending and reviewed KYC requests. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/requests")
    public ResponseEntity<List<VerificationRequestDto>> getAllVerificationRequests() {
        return ResponseEntity.ok(verificationService.getAllVerificationRequests());
    }
}
