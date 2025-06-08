package project.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import project.yugo.auth.entity.VerificationAttempts;
import project.yugo.auth.entity.enums.OtpType;
import project.yugo.auth.entity.enums.VerificationPurpose;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
@Repository
public interface VerificationAttempsRepository extends JpaRepository<VerificationAttempts, UUID> {
    // Remove or fix this line:
    // Optional<VerificationAttempts> findByUserIdAndType(UUID userId, OtpType type);

    // Use the correct field names:
    Optional<VerificationAttempts> findByUser_IdAndAttemptType(UUID userId, VerificationPurpose attemptType);

    // Remove or fix this line:
    // long countByUserIdAndType(UUID userId, OtpType type);
}
