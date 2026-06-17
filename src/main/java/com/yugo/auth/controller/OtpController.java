package com.yugo.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.dto.request.OtpRequest;
import com.yugo.auth.dto.request.OtpVerifyRequest;
import com.yugo.auth.dto.response.OtpResponse;
import com.yugo.auth.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth/otp")
@RequiredArgsConstructor
@Tag(name = "OTP", description = "One-time password for phone verification before registration or login")
public class OtpController {

    private final AuthService authService;

    @Operation(
        summary = "Send OTP",
        description = "Sends a one-time password to the user's phone number. Call this before registration to verify the phone."
    )
    @ApiResponse(responseCode = "200", description = "OTP sent successfully")
    @PostMapping("/send")
    public ResponseEntity<OtpResponse> sendOtp(@Valid @RequestBody OtpRequest request) {
        authService.sendOtp(request.getRecipient(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(false)
                        .message("OTP sent successfully to " + request.getRecipient())
                        .build()
        );
    }

    @Operation(
        summary = "Verify OTP",
        description = "Verifies the OTP code entered by the user. Must be called before registration to confirm phone ownership."
    )
    @ApiResponse(responseCode = "200", description = "Returns verified=true if code is correct")
    @PostMapping("/verify")
    public ResponseEntity<OtpResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        boolean verified = authService.verifyOtp(request.getRecipient(), request.getCode(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(verified)
                        .message(verified ? "OTP verified successfully" : "OTP verification failed")
                        .build()
        );
    }

    @Operation(
        summary = "Resend OTP",
        description = "Resends the OTP to the same phone number. Use if the user did not receive the first one."
    )
    @ApiResponse(responseCode = "200", description = "OTP resent successfully")
    @PostMapping("/resend")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody OtpRequest request) {
        authService.sendOtp(request.getRecipient(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(false)
                        .message("OTP resent successfully to " + request.getRecipient())
                        .build()
        );
    }
}
