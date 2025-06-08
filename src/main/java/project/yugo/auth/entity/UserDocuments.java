package project.yugo.auth.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import project.yugo.auth.entity.enums.DocumentVerificationStatus;
import project.yugo.auth.entity.enums.DocumentType;
import project.yugo.auth.entity.enums.VerificationPurpose;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_documents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDocuments {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "doc_id", unique = true, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20)
    private DocumentType documentType = DocumentType.OTHER;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_purpose", length = 30)
    private VerificationPurpose verificationPurpose = VerificationPurpose.IDENTITY_VERIFICATION;

    @Column(name = "s3_path", nullable = false, columnDefinition = "TEXT")
    @NotNull
    private String documentUrl;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;


    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private DocumentVerificationStatus status = DocumentVerificationStatus.PENDING;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt; // When admin verified the document

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "reviewed_by")
    private UUID reviewedBy; // Admin user_id
}