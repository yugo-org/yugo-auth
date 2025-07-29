package com.yugo.auth.repository;


import com.yugo.auth.entity.VerificationRequest;
import com.yugo.common.enums.verification.VerificationRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, UUID> {
    // Corrected query method - uses "user.id" instead of "user.userId"
    List<VerificationRequest> findByUser_Id(UUID userId);

    // Other methods remain the same
    List<VerificationRequest> findByStatus(VerificationRequestStatus status);
    Optional<VerificationRequest> findByRequestIdAndStatus(UUID requestId, VerificationRequestStatus status);
}