package com.yugo.auth.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.yugo.auth.entity.enums.DocumentVerificationStatus;
import com.yugo.auth.entity.enums.DocumentType;
import com.yugo.auth.entity.enums.VerificationPurpose;

import java.time.LocalDateTime;
import java.util.UUID;


import lombok.*;

@Entity
@Table(name = "user_documents")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDocuments {

    @Id
    @GeneratedValue
    @Column(name = "doc_id")
    private UUID docId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verification_request_id")
    private VerificationRequest verificationRequest;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false)
    private DocumentType docType;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_purpose")
    private VerificationPurpose verificationPurpose;

    @Column(name = "s3_path", nullable = false)
    private String s3Path;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentVerificationStatus status;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "document_number")
    private String documentNumber;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
}