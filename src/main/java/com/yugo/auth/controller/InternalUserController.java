package com.yugo.auth.controller;

import com.yugo.auth.service.AuthService;
import com.yugo.common.enums.UserType;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final AuthService authService;

    @Operation(hidden = true)
    @GetMapping("/{userId}/type")
    public ResponseEntity<UserType> getUserType(@PathVariable UUID userId) {
        return ResponseEntity.ok(authService.getUserTypeFor(userId));
    }
}
