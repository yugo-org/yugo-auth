package com.yugo.auth.dto.response;
import com.yugo.common.enums.verification.VerificationRequestStatus;
import com.yugo.common.enums.verification.VerificationRequestType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class VerificationRequestResponse {
    private UUID requestId;
    private VerificationRequestStatus status;
    private VerificationRequestType type;
    private String message;
}