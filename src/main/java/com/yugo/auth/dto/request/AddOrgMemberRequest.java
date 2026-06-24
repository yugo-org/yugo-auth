package com.yugo.auth.dto.request;

import com.yugo.auth.entity.enums.OrgRole;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AddOrgMemberRequest {
    @NotNull
    private UUID userId;

    @NotNull
    private OrgRole orgRole;
}
