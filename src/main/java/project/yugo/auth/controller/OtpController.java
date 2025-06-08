package project.yugo.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import project.yugo.auth.dto.request.OtpRequest;
import project.yugo.auth.dto.request.OtpVerifyRequest;
import project.yugo.auth.dto.response.OtpResponse;
import project.yugo.auth.service.AuthService;

@RestController
@RequestMapping("/api/auth/otp")
@RequiredArgsConstructor
public class OtpController {

    private final AuthService authService;

    @PostMapping("/send")
    public ResponseEntity<OtpResponse> sendOtp(@Valid @RequestBody OtpRequest request) {
        authService.sendOtp(request.getRecipient(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(false)
                        .message("📲 OTP sent successfully to " + request.getRecipient())
                        .build()
        );
    }

    @PostMapping("/verify")
    public ResponseEntity<OtpResponse> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        boolean verified = authService.verifyOtp(request.getRecipient(), request.getCode(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(verified)
                        .message(verified ? "✅ OTP verified successfully" : "❌ OTP verification failed")
                        .build()
        );
    }

    @PostMapping("/resend")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody OtpRequest request) {
        authService.sendOtp(request.getRecipient(), request.getType());
        return ResponseEntity.ok(
                OtpResponse.builder()
                        .verified(false)
                        .message("🔁 OTP resent successfully to " + request.getRecipient())
                        .build()
        );
    }
}
