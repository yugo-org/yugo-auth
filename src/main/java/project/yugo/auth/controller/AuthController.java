package project.yugo.auth.controller;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import project.yugo.auth.dto.AuthRequest;
import project.yugo.auth.dto.AuthResponse;
import project.yugo.auth.dto.RefreshTokenRequest;
import project.yugo.auth.service.AuthService;
import project.yugo.auth.service.RefreshTokenService;

@RequiredArgsConstructor
@RestController
@Tag(name = "Authentication", description = "Authentication APIs")
@RequestMapping("/api/auth")
public class AuthController {


    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;



    @PostMapping("/login")
    @Operation(summary = "User login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest authRequest) {
        return ResponseEntity.ok(authService.authenticate(authRequest));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest refreshTokenRequest) {
        return ResponseEntity.ok(authService.refreshAccessToken(refreshTokenRequest));
    }

    @PostMapping("/logout")
    @Operation(summary = "User logout")
    public ResponseEntity<AuthResponse> logout(@RequestHeader("Authorization") String authHeader) {
        authService.logoutUser(authHeader);
        return ResponseEntity.noContent().build();
    }


}

