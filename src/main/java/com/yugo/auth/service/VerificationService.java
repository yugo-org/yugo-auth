package com.yugo.auth.service;

import com.yugo.auth.dto.request.VerificationSubmissionDto;
import com.yugo.auth.dto.response.VerificationRequestResponse;
import com.yugo.auth.entity.User;
import com.yugo.auth.entity.UserDocument;
import com.yugo.auth.entity.VerificationRequest;
import com.yugo.auth.entity.enums.*;
import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.ResourceNotFoundException;
import com.yugo.auth.exception.UnauthorizedException;
import com.yugo.auth.repository.UserDocumentRepository;
import com.yugo.auth.repository.UserRepository;
import com.yugo.auth.repository.VerificationRequestRepository;
import com.yugo.common.dto.auth.DocumentDto;
import com.yugo.common.dto.auth.verification.VerificationRequestDto;
import com.yugo.common.dto.auth.verification.VerificationReviewDto;
import com.yugo.common.dto.auth.verification.VerificationReviewResponse;
import com.yugo.common.enums.KycStatus;
import com.yugo.common.enums.UserType;
import com.yugo.common.enums.verification.VerificationRequestStatus;
import com.yugo.common.enums.verification.VerificationRequestType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VerificationService {

    private final VerificationRequestRepository requestRepository;
    private final UserDocumentRepository documentRepository;
    private final UserRepository userRepository;
//    private final NotificationService notificationService;

    @Transactional
    public VerificationRequestResponse submitVerificationRequest(VerificationSubmissionDto request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

//         Validate if documents exist and belong to the user
        List<UserDocument> documents = documentRepository.findAllById(request.getDocumentIds());
        if (documents.isEmpty()) {
            throw new InvalidInputException("No valid documents provided");
        }

        // Ensure documents belong to the user
        documents.forEach(doc -> {
            if (!doc.getUser().getId().equals(user.getId())) {
                throw new InvalidInputException("Document does not belong to user");
            }
        });

        // Create verification request
        VerificationRequest verificationRequest = VerificationRequest.builder()
                .user(user)
                .requestType(VerificationRequestType.valueOf(String.valueOf(request.getRequestType())))
                .status(VerificationRequestStatus.PENDING)
                .build();

        VerificationRequest savedRequest = requestRepository.save(verificationRequest);

        if (request.getRequestType() == VerificationRequestType.IDENTITY_VERIFICATION) {
            user.setKycStatus(KycStatus.PENDING);
            userRepository.save(user);
        }

        // Link documents to the verification request
        documents.forEach(doc -> {
            doc.setVerificationRequest(savedRequest);
            doc.setStatus(DocumentStatus.PENDING_VERIFICATION);
        });
        documentRepository.saveAll(documents);

        return VerificationRequestResponse.builder()
                .requestId(savedRequest.getRequestId())
                .status(savedRequest.getStatus())
                .type(savedRequest.getRequestType())
                .message("Verification request submitted")
                .build();
    }

    @Transactional
    public VerificationReviewResponse reviewVerificationRequest(UUID requestId, VerificationReviewDto review, UUID adminId) {
        VerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Verification request not found"));

        if (request.getStatus() != VerificationRequestStatus.PENDING) {
            throw new InvalidInputException("Request already processed");
        }

        // Update request status
        request.setStatus(review.isApproved() ? VerificationRequestStatus.APPROVED : VerificationRequestStatus.REJECTED);
        request.setReviewedAt(LocalDateTime.now());
        request.setReviewedBy(adminId);
        request.setRejectionReason(review.getRemarks());

        // Update documents status
        List<UserDocument> documents = documentRepository.findByVerificationRequest_RequestId(requestId);
        documents.forEach(doc -> {
            doc.setStatus(review.isApproved() ? DocumentStatus.APPROVED : DocumentStatus.REJECTED);
            doc.setReviewedAt(LocalDateTime.now());
            doc.setReviewedBy(adminId);
            if (!review.isApproved()) {
                doc.setRejectionReason(review.getRemarks());
            }
        });
        documentRepository.saveAll(documents);

        updateUserVerificationState(request.getUser(), request.getRequestType(), review.isApproved());

        // Notify user
//        notificationService.notifyUserOfVerificationResult(request.getUser(), request);

        return VerificationReviewResponse.builder()
                .requestId(request.getRequestId())
                .status(request.getStatus())
                .message(review.isApproved() ? "Verification approved" : "Verification rejected: " + review.getRemarks())
                .build();
    }

    private void updateUserVerificationState(User user, VerificationRequestType requestType, boolean approved) {
        switch (requestType) {
            case IDENTITY_VERIFICATION -> user.setKycStatus(approved ? KycStatus.APPROVED : KycStatus.REJECTED);
            case STUDENT_DISCOUNT -> {
                if (approved) {
                    user.setUserType(UserType.STUDENT);
                }
            }
            case SENIOR_DISCOUNT -> {
                if (approved) {
                    user.setUserType(UserType.SENIOR);
                }
            }
            case DISABILITY_DISCOUNT -> {
                if (approved) {
                    user.setUserType(UserType.DISABLED);
                }
            }
        }
        userRepository.save(user);
    }

    public List<VerificationRequestDto> getUserVerificationRequests(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return requestRepository.findByUser_Id(user.getId()).stream()
                .map(this::mapToDto)
                .toList();
    }

    public List<VerificationRequestDto> getAllVerificationRequests() {
        return requestRepository.findAll().stream()
                .map(this::mapToDto)
                .toList();
    }

    /** Fetch one request. Owner sees their own; ADMIN sees any. */
    public VerificationRequestDto getVerificationRequest(UUID requestId, UUID callerId, boolean isAdmin) {
        VerificationRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Verification request not found"));
        if (!isAdmin && !request.getUser().getId().equals(callerId)) {
            throw new UnauthorizedException("Not allowed to view this verification request");
        }
        return mapToDto(request);
    }

    /** Map a request to its DTO, resolving each document's private path to a public photo URL. */
    private VerificationRequestDto mapToDto(VerificationRequest request) {
        return VerificationRequestDto.builder()
                .requestId(request.getRequestId())
                .status(request.getStatus())
                .requestType(request.getRequestType())
                .documents(request.getDocuments().stream()
                        .map(doc -> DocumentDto.builder()
                                .docId(doc.getDocId())
                                .docType(doc.getDocType())
                                .s3Path(generatePublicUrl(doc.getS3Path(), PUBLIC_R2_DOMAIN))
                                .build())
                        .toList())
                .createdAt(request.getCreatedAt())
                .build();
    }

    private static final String PUBLIC_R2_DOMAIN = "https://pub-377bdd0bc409455083006a5c41841f12.r2.dev/";

    private String generatePublicUrl(String s3Path, String publicBaseUrl) {
        // s3Path: https://<bucket>.r2.cloudflarestorage.com/yugo-files/<key>
        int index = s3Path.indexOf("/yugo-files/");
        if (index == -1) return s3Path; // fallback
        String key = s3Path.substring(index + "/yugo-files/".length());
        return publicBaseUrl + key;
    }

}
