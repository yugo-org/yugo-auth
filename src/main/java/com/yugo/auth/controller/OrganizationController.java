package com.yugo.auth.controller;

import com.yugo.auth.dto.request.AddOrgMemberRequest;
import com.yugo.auth.dto.request.CreateOrgRequest;
import com.yugo.auth.dto.request.CreateOperatorRequest;
import com.yugo.auth.dto.request.OrgFilterRequest;
import com.yugo.auth.dto.response.OrgMemberResponse;
import com.yugo.auth.dto.response.OrgResponse;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.enums.OrgType;
import com.yugo.auth.service.OrganizationService;
import com.yugo.common.dto.auth.UserResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Organizations", description = "Org and operator management. ADMIN creates orgs; ORG_OWNER manages members.")
public class OrganizationController {

    private final OrganizationService orgService;

    // ── Admin: org CRUD ──────────────────────────────────────────────────────

    @PostMapping("/api/v1/organizations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create organization", security = @SecurityRequirement(name = "bearerAuth"))
    public OrgResponse createOrg(@Valid @RequestBody CreateOrgRequest req) {
        return orgService.createOrg(req);
    }

    @GetMapping("/api/v1/organizations")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "List all organizations",
            description = "Returns all organizations. Supports pagination, sorting, and filtering. ADMIN only.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @Parameters({
            @Parameter(name = "page",      in = ParameterIn.QUERY, description = "Page number (0-based)",     example = "0",          schema = @Schema(type = "integer", defaultValue = "0")),
            @Parameter(name = "size",      in = ParameterIn.QUERY, description = "Records per page",          example = "20",         schema = @Schema(type = "integer", defaultValue = "20")),
            @Parameter(name = "sort",      in = ParameterIn.QUERY, description = "Sort field and direction",  example = "name,asc",   schema = @Schema(type = "string")),
            @Parameter(name = "name",      in = ParameterIn.QUERY, description = "Partial name match",        example = "Kathmandu",  schema = @Schema(type = "string")),
            @Parameter(name = "regNumber", in = ParameterIn.QUERY, description = "Partial reg number match",  example = "REG",        schema = @Schema(type = "string")),
            @Parameter(name = "type",      in = ParameterIn.QUERY, description = "Exact org type",            example = "OPERATOR",   schema = @Schema(implementation = OrgType.class)),
            @Parameter(name = "active",    in = ParameterIn.QUERY, description = "Filter by active status",   example = "true",       schema = @Schema(type = "boolean"))
    })
    public ResponseEntity<Page<OrgResponse>> listOrgs(
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable,
            @Parameter(hidden = true) @ModelAttribute OrgFilterRequest filter) {
        return ResponseEntity.ok(orgService.listOrgs(pageable, filter));
    }

    // ── Operator user creation ───────────────────────────────────────────────

    @PostMapping("/api/v1/operators")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create operator user (optionally assign to org)",
               description = "Creates a new user with operator/conductor/driver role. Pass orgId+orgRole to assign immediately.",
               security = @SecurityRequirement(name = "bearerAuth"))
    public UserResponse createOperator(@Valid @RequestBody CreateOperatorRequest req) {
        User user = orgService.createOperator(req);
        return UserResponse.builder()
                .id(user.getId())
                .phone(user.getPhone())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole().name())
                .userType(user.getUserType().name())
                .isActive(user.isActive())
                .build();
    }

    // ── Org member management ────────────────────────────────────────────────

    @PostMapping("/api/v1/organizations/{orgId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN') or hasRole('ORG_OWNER')")
    @Operation(summary = "Add member to org", security = @SecurityRequirement(name = "bearerAuth"))
    public OrgMemberResponse addMember(@PathVariable UUID orgId,
                                       @Valid @RequestBody AddOrgMemberRequest req) {
        return orgService.addMember(orgId, req);
    }

    @DeleteMapping("/api/v1/organizations/{orgId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN') or hasRole('ORG_OWNER')")
    @Operation(summary = "Remove member from org", security = @SecurityRequirement(name = "bearerAuth"))
    public void removeMember(@PathVariable UUID orgId, @PathVariable UUID userId) {
        orgService.removeMember(orgId, userId);
    }

    @GetMapping("/api/v1/organizations/{orgId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ORG_OWNER') or hasRole('ORG_MANAGER')")
    @Operation(summary = "Get org details", security = @SecurityRequirement(name = "bearerAuth"))
    public OrgResponse getOrg(@PathVariable UUID orgId) {
        return orgService.getOrg(orgId);
    }

    @GetMapping("/api/v1/organizations/{orgId}/members")
    @PreAuthorize("hasRole('ADMIN') or hasRole('ORG_OWNER') or hasRole('ORG_MANAGER')")
    @Operation(summary = "List org members", security = @SecurityRequirement(name = "bearerAuth"))
    public List<OrgMemberResponse> getMembers(@PathVariable UUID orgId) {
        return orgService.getMembers(orgId);
    }
}
