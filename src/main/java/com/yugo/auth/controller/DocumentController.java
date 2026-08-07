package com.yugo.auth.controller;

import com.yugo.common.enums.DocumentType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.dto.request.DocumentUploadRequest;
import com.yugo.auth.dto.response.DocumentUploadResponse;
import com.yugo.auth.service.DocumentService;
import org.springframework.web.multipart.MultipartFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Upload identity documents for KYC verification")
public class DocumentController {
    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);
    private final DocumentService documentService;

    @Operation(hidden = true)
    @GetMapping("/test")
    public String testEndpoint() {
        return "DocumentController is working!";
    }

    @Operation(
        summary = "Upload document",
        description = "Upload a KYC document (citizenship, student ID, etc.) to support a verification request. Accepted types: CITIZENSHIP, STUDENT_ID, DRIVING_LICENSE.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "Document uploaded, returns document URL and metadata")
    @PostMapping("/upload")
    public ResponseEntity<DocumentUploadResponse> uploadDocument(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("file") MultipartFile file,
            @RequestParam("purpose") String purpose,
            @RequestParam(value = "description", required = false) String description) {

        log.info("Document upload: userId={}, type={}, file={}", userId, documentType, file.getOriginalFilename());

        DocumentUploadRequest request = DocumentUploadRequest.builder()
                .userId(userId)
                .documentType(documentType)
                .file(file)
                .verificationPurpose(purpose)
                .description(description)
                .build();

        return ResponseEntity.ok(documentService.uploadDocument(request));
    }
}
