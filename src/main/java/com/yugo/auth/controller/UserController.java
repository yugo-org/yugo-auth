package com.yugo.auth.controller;

import com.yugo.auth.dto.request.AdminChangePasswordRequest;
import com.yugo.auth.dto.request.UpdateUserProfileRequest;
import com.yugo.auth.dto.request.UserFilterRequest;
import com.yugo.auth.security.UserPrincipal;
import com.yugo.auth.service.AuthService;
import com.yugo.auth.service.UserService;
import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.enums.KycStatus;
import com.yugo.common.enums.Role;
import com.yugo.common.enums.UserType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.service.DocumentService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users (Admin)", description = "User management. All write endpoints require ADMIN role.")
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
    @GetMapping("/ids")
    public List<UserResponse> getUserDetails(@RequestParam("userIds") List<UUID> userIds) {
        return userService.getUserDetails(userIds);
    }

    @Operation(
            summary = "List all users",
            description = "Returns all registered users. Supports pagination, sorting, and filtering. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @Parameters({
            // Pagination
            @Parameter(name = "page",     in = ParameterIn.QUERY, description = "Page number (0-based)",          example = "0",        schema = @Schema(type = "integer", defaultValue = "0")),
            @Parameter(name = "size",     in = ParameterIn.QUERY, description = "Number of records per page",     example = "20",       schema = @Schema(type = "integer", defaultValue = "20")),
            @Parameter(name = "sort",     in = ParameterIn.QUERY, description = "Sort field and direction",       example = "fullName,asc", schema = @Schema(type = "string")),

            // Filters
            @Parameter(name = "fullName", in = ParameterIn.QUERY, description = "Partial match on full name",     example = "Ram",      schema = @Schema(type = "string")),
            @Parameter(name = "phone",    in = ParameterIn.QUERY, description = "Partial match on phone number",  example = "98",       schema = @Schema(type = "string")),
            @Parameter(name = "role",     in = ParameterIn.QUERY, description = "Exact role match",               example = "OPERATOR", schema = @Schema(type = "string", allowableValues = {"PASSENGER", "OPERATOR", "ADMIN", "ORG_OWNER", "ORG_MANAGER", "CONDUCTOR", "DRIVER"})),
            @Parameter(name = "userType", in = ParameterIn.QUERY, description = "Exact user type match",          example = "REGULAR",  schema = @Schema(type = "string", allowableValues = {"REGULAR", "STUDENT", "SENIOR", "DISABLED"})),
            @Parameter(name = "kycStatus", in = ParameterIn.QUERY, description = "KYC status filter",             example = "PENDING",  schema = @Schema(implementation = KycStatus.class)),
            @Parameter(name = "phoneVerified", in = ParameterIn.QUERY, description = "Filter by phone verification state", example = "true", schema = @Schema(type = "boolean")),
            @Parameter(name = "emailVerified", in = ParameterIn.QUERY, description = "Filter by email verification state", example = "false", schema = @Schema(type = "boolean")),
            @Parameter(name = "isActive", in = ParameterIn.QUERY, description = "Filter by active/inactive",      example = "true",     schema = @Schema(type = "boolean"))
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @PageableDefault(size = 20, sort = "fullName", direction = Sort.Direction.ASC) Pageable pageable,
            @ModelAttribute UserFilterRequest filter) {
        return ResponseEntity.ok(userService.getAllUsers(pageable, filter));
    }


    @Operation(
        summary = "Get user by ID",
        description = "Returns a user's profile by their UUID. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable UUID userId) {
        return ResponseEntity.ok(userService.getUserById(userId));
    }

    @Operation(
        summary = "Update user profile",
        description = "Updates basic profile fields. ADMIN can update any user. Non-admin users can update only their own profile.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PatchMapping("/{userId}")
    public ResponseEntity<UserResponse> updateUserProfile(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ensureAdminOrSelf(userId, principal);
        return ResponseEntity.ok(userService.updateUserProfile(userId, request));
    }

    @Operation(
        summary = "Delete user",
        description = "Permanently deletes a user account. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID userId) {
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Change user role",
        description = "Assigns a new role (PASSENGER, OPERATOR, ADMIN) to a user. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/role")
    public ResponseEntity<Void> changeUserRole(@PathVariable UUID userId, @RequestParam Role role) {
        userService.changeUserRole(userId, role.toString().toUpperCase());
        return ResponseEntity.ok().build();
    }

    @Operation(
        summary = "Activate or deactivate user",
        description = "Toggles a user's active status. Deactivated users cannot log in. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/active")
    public ResponseEntity<Void> changeActiveStatus(@PathVariable UUID userId, @RequestParam boolean active) {
        authService.changeUserActivateStatus(userId, active);
        return ResponseEntity.ok().build();
    }

    @Operation(
        summary = "Change any user's password",
        description = "Sets a new password for the target user. ADMIN only.",
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    )
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{userId}/password")
    public ResponseEntity<Void> adminChangePassword(
            @PathVariable UUID userId,
            @Valid @RequestBody AdminChangePasswordRequest request) {
        userService.adminChangeUserPassword(userId, request);
        return ResponseEntity.ok().build();
    }

    private void ensureAdminOrSelf(UUID userId, UserPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Authentication required");
        }
        if (principal.getRole() == com.yugo.auth.entity.enums.Role.ADMIN || principal.getId().equals(userId)) {
            return;
        }
        throw new AccessDeniedException("You can only update your own profile");
    }
}
