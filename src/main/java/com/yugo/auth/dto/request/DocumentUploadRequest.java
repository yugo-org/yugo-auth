package com.yugo.auth.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import com.yugo.auth.entity.enums.DocumentType;

import java.util.UUID;


@Data
@Builder
public class DocumentUploadRequest {

    @NotNull
    private UUID userId; // UUID or from session if you use auth

    @NotNull
    private DocumentType documentType;

    @NotNull
    private MultipartFile file; // assume uploaded to Cloudflare R2 or similar

    private String verificationPurpose;

    private String description;
}
