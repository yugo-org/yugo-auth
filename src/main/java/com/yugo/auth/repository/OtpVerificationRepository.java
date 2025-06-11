// repository/OtpVerificationRepository.java
package com.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.yugo.auth.entity.OtpVerification;
import com.yugo.auth.entity.enums.OtpType;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, UUID> {
    Optional<OtpVerification> findTopByRecipientAndVerificationTypeAndIsUsedFalseOrderByCreatedAtDesc(
            String recipient, OtpType verificationType);
}
