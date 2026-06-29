package com.yugo.auth.dto.request;

import com.yugo.common.enums.KycStatus;
import lombok.Data;

@Data
public class UserFilterRequest {
    private String fullName;      // partial match
    private String phone;         // partial match
    private String role;          // exact: ADMIN, PASSENGER, OPERATOR
    private String userType;      // exact
    private KycStatus kycStatus;   // exact
    private Boolean phoneVerified; // exact
    private Boolean emailVerified; // exact
    private Boolean isActive;     // exact
}
