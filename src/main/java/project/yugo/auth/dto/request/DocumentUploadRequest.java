package project.yugo.auth.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import project.yugo.auth.entity.enums.DocumentType;


@Data
public class DocumentUploadRequest {

    @NotNull
    private String userId; // UUID or from session if you use auth

    @NotNull
    private DocumentType documentType;

    @NotNull
    private String documentUrl; // assume uploaded to Cloudflare R2 or similar

    private String description;
}
