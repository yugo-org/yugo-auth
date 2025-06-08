package project.yugo.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import project.yugo.auth.entity.enums.VerificationPurpose;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "verification_attempts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "attempt_type"})
)

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationAttempts {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "attempt_id", unique = true, nullable = false)
    private UUID attemptId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User userId;

    @Column(name = "attempt_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private VerificationPurpose attemptType;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 1;

    @Column(name = "last_attempt", nullable = false)
    private LocalDateTime lastAttempt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts = 0;
}