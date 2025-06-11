package com.yugo.auth.controller;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.yugo.auth.dto.request.DocumentUploadRequest;
import com.yugo.auth.dto.response.DocumentUploadResponse;
import com.yugo.auth.service.DocumentService;
import com.yugo.auth.entity.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<DocumentUploadResponse> uploadDocument(
            @RequestParam("userId") String userId,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description
    ) {
        DocumentUploadRequest request = new DocumentUploadRequest();
        request.setUserId(userId);
        request.setDocumentType(documentType);
        request.setFile(file);
        request.setDescription(description);

        DocumentUploadResponse response = documentService.uploadDocument(request);
        return ResponseEntity.ok(response);
    }
}
