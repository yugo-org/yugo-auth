package com.yugo.auth.service;

import com.yugo.auth.dto.request.AddOrgMemberRequest;
import com.yugo.auth.dto.request.CreateOrgRequest;
import com.yugo.auth.dto.request.CreateOperatorRequest;
import com.yugo.auth.dto.request.OrgFilterRequest;
import com.yugo.auth.dto.response.OrgMemberResponse;
import com.yugo.auth.dto.response.OrgResponse;
import com.yugo.auth.entity.OrgMember;
import com.yugo.auth.entity.Organization;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.enums.OrgRole;
import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.exception.DuplicateResourceException;
import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.repository.OrgMemberRepository;
import com.yugo.auth.repository.OrganizationRepository;
import com.yugo.auth.repository.UserRepository;
import com.yugo.auth.spec.OrgSpecification;
import com.yugo.common.enums.KycStatus;
import com.yugo.common.enums.UserType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationService {

    private final OrganizationRepository orgRepo;
    private final OrgMemberRepository memberRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public OrgResponse createOrg(CreateOrgRequest req) {
        if (req.getRegNumber() != null && orgRepo.existsByRegNumber(req.getRegNumber())) {
            throw new DuplicateResourceException("Organization with reg number already exists");
        }
        Organization org = Organization.builder()
                .name(req.getName())
                .type(req.getType())
                .regNumber(req.getRegNumber())
                .phone(req.getPhone())
                .address(req.getAddress())
                .build();
        org = orgRepo.save(org);
        log.info("Created organization {} ({})", org.getName(), org.getId());
        return toOrgResponse(org, 0);
    }

    @Transactional
    public OrgMemberResponse addMember(UUID orgId, AddOrgMemberRequest req) {
        Organization org = orgRepo.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found: " + orgId));

        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + req.getUserId()));

        if (memberRepo.existsByOrgIdAndUserIdAndActiveTrue(orgId, req.getUserId())) {
            throw new DuplicateResourceException("User already active member of this org");
        }

        // Deactivate any existing active membership in another org
        memberRepo.findByUserIdAndActiveTrue(req.getUserId()).ifPresent(existing -> {
            existing.setActive(false);
            memberRepo.save(existing);
        });

        // Update user role to match org role
        Role newRole = orgRoleToUserRole(req.getOrgRole());
        user.setRole(newRole);
        userRepo.save(user);

        OrgMember member = OrgMember.builder()
                .orgId(orgId)
                .userId(req.getUserId())
                .orgRole(req.getOrgRole())
                .build();
        member = memberRepo.save(member);
        log.info("Added user {} to org {} as {}", req.getUserId(), orgId, req.getOrgRole());
        return toMemberResponse(member);
    }

    @Transactional
    public void removeMember(UUID orgId, UUID userId) {
        OrgMember member = memberRepo.findByOrgIdAndUserId(orgId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found"));
        member.setActive(false);
        memberRepo.save(member);

        // Revert user role to OPERATOR
        userRepo.findById(userId).ifPresent(user -> {
            user.setRole(Role.OPERATOR);
            userRepo.save(user);
        });
    }

    @Transactional(readOnly = true)
    public List<OrgMemberResponse> getMembers(UUID orgId) {
        if (!orgRepo.existsById(orgId)) {
            throw new ResourceNotFoundException("Organization not found: " + orgId);
        }
        return memberRepo.findByOrgIdAndActiveTrue(orgId).stream()
                .map(this::toMemberResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<OrgResponse> listOrgs(Pageable pageable, OrgFilterRequest filter) {

        Page<Organization> page = orgRepo.findAll(
                OrgSpecification.withFilter(filter), pageable);

        if (page.isEmpty()) {
            return Page.empty(pageable);
        }

        // ONE count query for all orgs on this page
        List<UUID> orgIds = page.getContent().stream()
                .map(Organization::getId)
                .toList();

        Map<UUID, Long> memberCounts = memberRepo.countActiveByOrgIds(orgIds)
                .stream()
                .collect(Collectors.toMap(
                        row -> (UUID) row[0],
                        row -> (Long) row[1]
                ));

        return page.map(org -> toOrgResponse(
                org,
                memberCounts.getOrDefault(org.getId(), 0L).intValue()
        ));
    }

    @Transactional(readOnly = true)
    public OrgResponse getOrg(UUID orgId) {
        Organization org = orgRepo.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found: " + orgId));
        int count = memberRepo.findByOrgIdAndActiveTrue(orgId).size();
        return toOrgResponse(org, count);
    }

    @Transactional
    public User createOperator(CreateOperatorRequest req) {
        if (userRepo.existsByPhone(req.getPhone())) {
            throw new DuplicateResourceException("Phone already registered");
        }
        if (req.getOrgId() != null && req.getOrgRole() == null) {
            throw new InvalidInputException("orgRole required when orgId is set");
        }

        Role role = req.getOrgId() != null ? orgRoleToUserRole(req.getOrgRole()) : Role.OPERATOR;

        User user = User.builder()
                .phone(req.getPhone())
                .fullName(req.getFullName())
                .password(passwordEncoder.encode(req.getPassword()))
                .role(role)
                .userType(UserType.REGULAR)
                .active(true)
                .phoneVerified(false)
                .emailVerified(false)
                .kycStatus(KycStatus.NOT_SUBMITTED)
                .build();
        user = userRepo.save(user);

        if (req.getOrgId() != null) {
            orgRepo.findById(req.getOrgId())
                    .orElseThrow(() -> new ResourceNotFoundException("Organization not found: " + req.getOrgId()));
            OrgMember member = OrgMember.builder()
                    .orgId(req.getOrgId())
                    .userId(user.getId())
                    .orgRole(req.getOrgRole())
                    .build();
            memberRepo.save(member);
        }
        return user;
    }

    public Optional<OrgMember> getActiveMembership(UUID userId) {
        return memberRepo.findByUserIdAndActiveTrue(userId);
    }

    private Role orgRoleToUserRole(OrgRole orgRole) {
        return switch (orgRole) {
            case OWNER -> Role.ORG_OWNER;
            case MANAGER -> Role.ORG_MANAGER;
            // Drivers and conductors are both OPERATOR at the auth level (the domain's
            // single operator role); DRIVER/CONDUCTOR stays their org membership role.
            case CONDUCTOR, DRIVER -> Role.OPERATOR;
        };
    }

    private OrgResponse toOrgResponse(Organization org, int memberCount) {
        return OrgResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .type(org.getType())
                .regNumber(org.getRegNumber())
                .phone(org.getPhone())
                .address(org.getAddress())
                .active(org.isActive())
                .memberCount(memberCount)
                .createdAt(org.getCreatedAt())
                .build();
    }

    private OrgMemberResponse toMemberResponse(OrgMember m) {
        User user = userRepo.findById(m.getUserId()).orElse(null);
        return OrgMemberResponse.builder()
                .id(m.getId())
                .userId(m.getUserId())
                .fullName(user != null ? user.getFullName() : null)
                .phone(user != null ? user.getPhone() : null)
                .email(user != null ? user.getEmail() : null)
                .orgRole(m.getOrgRole())
                .active(m.isActive())
                .joinedAt(m.getJoinedAt())
                .build();
    }
}
