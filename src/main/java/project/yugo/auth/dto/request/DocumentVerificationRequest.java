package project.yugo.auth.dto.request;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Data
public class DocumentVerificationRequest {

    @NotNull
    private UUID documentId;

    @NotNull
    private Boolean approved;

    @NotNull
    private UUID reviewerId; // UUID of the admin or reviewer

    private String remarks;
}
