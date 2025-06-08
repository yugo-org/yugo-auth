package project.yugo.auth.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import project.yugo.auth.dto.request.DocumentUploadRequest;
import project.yugo.auth.dto.request.DocumentVerificationRequest;
import project.yugo.auth.dto.response.DocumentVerificationResponse;
import project.yugo.auth.entity.User;
import project.yugo.auth.entity.UserDocuments;
import project.yugo.auth.entity.enums.DocumentVerificationStatus;
import project.yugo.auth.entity.enums.UserType;
import project.yugo.auth.entity.enums.UserVerificationStatus;
import project.yugo.auth.entity.enums.VerificationPurpose;
import project.yugo.auth.exception.InvalidInputException;
import project.yugo.auth.exception.ResourceNotFoundException;
import project.yugo.auth.repository.UserRepository;
import project.yugo.auth.repository.UserDocumentRepository;
import project.yugo.auth.dto.response.DocumentUploadResponse;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final UserRepository userRepository;
    private final UserDocumentRepository documentRepository;
    private final CloudflareService cloudflareService;


    public DocumentUploadResponse uploadDocument(DocumentUploadRequest request) {
        User user = userRepository.findById(UUID.fromString(request.getUserId()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String imageUrl = cloudflareService.uploadImage(request.getFile());

        UserDocuments doc = UserDocuments.builder()
                .user(user)
                .documentType(request.getDocumentType())
                .documentUrl(imageUrl)
                .status(DocumentVerificationStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        if (request.getVerificationPurpose() != null) {
            doc.setVerificationPurpose(VerificationPurpose.valueOf(request.getVerificationPurpose().toUpperCase()));
        } else {
            doc.setVerificationPurpose(VerificationPurpose.IDENTITY_VERIFICATION);
        }

        UserDocuments saved = documentRepository.save(doc);

        log.info("📁 Document uploaded for user {}: {}", user.getId(), doc.getDocumentType());

        return new DocumentUploadResponse(saved.getId().toString(), "Document uploaded and pending verification");
    }




    @Transactional
    public DocumentVerificationResponse verifyDocument(DocumentVerificationRequest request) {
            UserDocuments doc = (UserDocuments) documentRepository.findByUser(request.getUser());
            if(doc == null) {
                throw new ResourceNotFoundException("Documents not found");
            }

        if (doc.getStatus() != DocumentVerificationStatus.PENDING) {
            throw new InvalidInputException("Document already reviewed");
        }

        doc.setStatus(request.getApproved() ? DocumentVerificationStatus.APPROVED : DocumentVerificationStatus.REJECTED);

        doc.setReviewedAt(LocalDateTime.now());
        doc.setReviewedBy(request.getReviewerId());
        if(doc.getStatus() == DocumentVerificationStatus.REJECTED) {
            doc.setRejectionReason(request.getRemarks());

        }
        documentRepository.save(doc);

        // Update user's status or type if needed
        User user = doc.getUser();

        if (request.getApproved()) {
            switch (doc.getDocumentType()) {
                case CITIZENSHIP -> user.setVerificationStatus(UserVerificationStatus.CITIZENSHIP_VERIFIED);
                case STUDENT_ID -> user.setUserType(UserType.STUDENT);
                case SENIOR_CITIZEN_ID -> user.setUserType(UserType.SENIOR);
                case DISABILITY_CERTIFICATE -> user.setUserType(UserType.DISABLED);
                default -> log.info("No userType/status change for document type: {}", doc.getDocumentType());
            }
            userRepository.save(user);
        }

        return DocumentVerificationResponse.builder()
                .documentId(doc.getId())
                .status(doc.getStatus().name())
                .message(request.getApproved() ? "Document approved and user updated" : "Document rejected")
                .build();
    }
}
