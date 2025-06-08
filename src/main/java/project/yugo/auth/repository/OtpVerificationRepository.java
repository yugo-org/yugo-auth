// repository/OtpVerificationRepository.java
package project.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import project.yugo.auth.entity.OtpVerification;
import project.yugo.auth.entity.enums.OtpType;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {
    Optional<OtpVerification> findTopByRecipientAndVerificationTypeAndIsUsedFalseOrderByCreatedAtDesc(
            String recipient, OtpType verificationType);
}
