package project.yugo.auth.service;


import jakarta.validation.Valid;
import org.springframework.stereotype.Service;
import project.yugo.auth.dto.AuthRequest;
import project.yugo.auth.dto.AuthResponse;
import project.yugo.auth.dto.RefreshTokenRequest;
import project.yugo.auth.exception.UnauthorizedException;

@Service
public class AuthService {
    public AuthResponse authenticate(@Valid AuthRequest authRequest) {
        // Here you would typically check the credentials against a database or an external service.
        // For demonstration purposes, we will return a dummy AuthResponse.

        if ("1234567890".equals(authRequest.getPhone()) && "password123".equals(authRequest.getPassword())) {
            return new AuthResponse("dummyAccessToken", "dummyRefreshToken");
        } else {
            throw new UnauthorizedException("Invalid phone number or password");
        }
    }

    public AuthResponse refreshAccessToken(@Valid RefreshTokenRequest refreshTokenRequest) {
        // Here you would typically validate the refresh token and issue a new access token.
        // For demonstration purposes, we will return a dummy AuthResponse.

        if ("dummyRefreshToken".equals(refreshTokenRequest.getRefreshToken())) {
            return new AuthResponse("newDummyAccessToken", "newDummyRefreshToken");
        } else {
            throw new UnauthorizedException("Invalid refresh token");
        }
    }

    public void logoutUser(String authHeader) {
        //unimplemented
    }
}
