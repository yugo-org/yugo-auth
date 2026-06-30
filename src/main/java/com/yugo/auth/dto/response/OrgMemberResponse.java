package com.yugo.auth.dto.response;

import com.yugo.auth.entity.enums.OrgRole;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class OrgMemberResponse {
    private UUID id;
    private UUID userId;
    private String fullName;
    private String phone;
    private String email;
    private OrgRole orgRole;
    private boolean active;
    private Instant joinedAt;
}
