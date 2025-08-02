package com.yugo.auth.controller;
import com.yugo.common.enums.DocumentType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.dto.request.DocumentUploadRequest;
import com.yugo.auth.dto.response.DocumentUploadResponse;
import com.yugo.auth.service.DocumentService;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PostMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;


@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {
    private static final Logger log = LoggerFactory.getLogger(DocumentController.class);
    private final DocumentService documentService;

    @GetMapping("/test")
    public String testEndpoint() {
        return "DocumentController is working!";
    }

    @PostMapping("/upload")
    public ResponseEntity<DocumentUploadResponse> uploadDocument(
            @RequestParam("userId") UUID userId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "purpose") String purpose,
            @RequestParam(value = "description", required = false) String description) {

        log.info("Received upload request:");
        log.info("- User ID: {}", userId);
        log.info("- Document Type: {}", documentType);
        log.info("- File: {} ({} bytes, {})",
            file.getOriginalFilename(),
            file.getSize(),
            file.getContentType());
        log.info("- Purpose: {}", purpose);
        if (description != null) {
            log.info("- Description: {}", description);
        }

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
