package com.yugo.auth.dto.request;

import com.yugo.auth.entity.enums.OrgRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateOperatorRequest {
    @NotBlank
    private String phone;

    @NotBlank
    private String fullName;

    @NotBlank
    @Size(min = 6)
    private String password;

    /** Optional: assign immediately to this org */
    private UUID orgId;

    /** Required if orgId is set */
    private OrgRole orgRole;
}
