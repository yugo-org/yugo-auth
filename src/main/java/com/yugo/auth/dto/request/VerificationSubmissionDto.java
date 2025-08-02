package com.yugo.auth.dto.request;
import com.yugo.common.enums.UserVerificationStatus;
import com.yugo.common.enums.verification.VerificationRequestType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationSubmissionDto {
    @NotNull
    private UUID userId;

    private String fullName;
    private String phone;

    private UserVerificationStatus status;

    @NotNull
    private VerificationRequestType requestType;
//    @NotNull
    @Size(min = 1, message = "At least one document required")
    private List<UUID> documentIds;

    private String remarks;
}