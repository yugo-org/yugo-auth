package project.yugo.auth.controller;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import project.yugo.auth.dto.request.DocumentUploadRequest;
import project.yugo.auth.dto.response.DocumentUploadResponse;
import project.yugo.auth.service.DocumentService;
import project.yugo.auth.entity.enums.DocumentType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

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
