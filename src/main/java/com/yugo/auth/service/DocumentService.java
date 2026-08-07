package com.yugo.auth.service;

import com.yugo.auth.entity.enums.DocumentStatus;
import com.yugo.auth.entity.enums.VerificationPurpose;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.yugo.auth.dto.request.DocumentUploadRequest;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.UserDocument;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.repository.UserRepository;
import com.yugo.auth.repository.UserDocumentRepository;
import com.yugo.auth.dto.response.DocumentUploadResponse;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final UserRepository userRepository;
    private final UserDocumentRepository documentRepository;
    private final CloudflareService cloudflareService;

    public DocumentUploadResponse uploadDocument(DocumentUploadRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String fileUrl = cloudflareService.uploadImage(request.getFile());
        if (fileUrl == null || fileUrl.isEmpty()) {
            throw new ResourceNotFoundException("Failed to upload document to Cloudflare");
        }

        if (request.getVerificationPurpose() == null) {
            throw new IllegalArgumentException("Verification purpose must not be null");
        }

        UserDocument doc = UserDocument.builder()
                .user(user)
                .docType(request.getDocumentType())
                .s3Path(fileUrl)
                .status(DocumentStatus.PENDING)
                .verificationPurpose(parsePurpose(request.getVerificationPurpose()))
                .build();

        UserDocument savedDoc = documentRepository.save(doc);

        return DocumentUploadResponse.builder()
                .documentId(String.valueOf(savedDoc.getDocId()))
//                .documentUrl(fileUrl)
                .message("Document uploaded successfully")
                .build();
    }

    /** Parse the verification purpose leniently; unknown/blank values fall back to OTHER. */
    private VerificationPurpose parsePurpose(String purpose) {
        if (purpose == null || purpose.isBlank()) return VerificationPurpose.OTHER;
        try {
            return VerificationPurpose.valueOf(purpose.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return VerificationPurpose.OTHER;
        }
    }
}