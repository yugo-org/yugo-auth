package project.yugo.auth.controller;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import project.yugo.auth.dto.request.DocumentUploadRequest;
import project.yugo.auth.dto.response.DocumentUploadResponse;
import project.yugo.auth.service.DocumentService;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping("/upload")
    public ResponseEntity<DocumentUploadResponse> uploadDocument(@Valid @RequestBody DocumentUploadRequest request) {
        DocumentUploadResponse response = documentService.uploadDocument(request);
        return ResponseEntity.ok(response);
    }
}
