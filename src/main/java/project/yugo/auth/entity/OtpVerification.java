package project.yugo.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import project.yugo.auth.entity.enums.OtpType;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "otp_verifications",
        indexes = {
                @Index(name = "idx_otp_user_recipient", columnList = "user_id, recipient"),
                @Index(name = "idx_otp_expiry", columnList = "expires_at")
        })
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpVerification {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "otp_id", nullable = false, unique = true)
    private UUID otpId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User userId;

    @Column(nullable = false)
    private String recipient; // phone or email

    @Column(name = "verification_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private OtpType verificationType; // PHONE, EMAIL, PASSWORD_RESET

    @Column(nullable = false, length = 10)
    private String code;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "is_used", nullable = false)
    private boolean isUsed = false;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
