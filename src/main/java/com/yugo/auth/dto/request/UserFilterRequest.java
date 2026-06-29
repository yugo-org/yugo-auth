package com.yugo.auth.dto.request;

import com.yugo.common.enums.UserVerificationStatus;
import lombok.Data;

@Data
public class UserFilterRequest {
    private String fullName;      // partial match
    private String phone;         // partial match
    private String role;          // exact: ADMIN, PASSENGER, OPERATOR
    private String userType;      // exact
    private UserVerificationStatus userVerificationStatus;  // exact
    private Boolean isActive;     // exact
}
