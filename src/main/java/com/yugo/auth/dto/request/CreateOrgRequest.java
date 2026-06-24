package com.yugo.auth.dto.request;

import com.yugo.auth.entity.enums.OrgType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateOrgRequest {
    @NotBlank
    private String name;

    @NotNull
    private OrgType type;

    private String regNumber;
    private String phone;
    private String address;
}
