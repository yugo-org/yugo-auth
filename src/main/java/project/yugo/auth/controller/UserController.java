package project.yugo.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import project.yugo.auth.dto.request.DocumentVerificationRequest;
import project.yugo.auth.dto.response.DocumentVerificationResponse;
import project.yugo.auth.service.DocumentService;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final DocumentService verificationService;

    @PostMapping("/document/verify")
    public ResponseEntity<DocumentVerificationResponse> verifyDocument(@Valid @RequestBody DocumentVerificationRequest request) {
        DocumentVerificationResponse response = verificationService.verifyDocument(request);
        return ResponseEntity.ok(response);
    }

}
