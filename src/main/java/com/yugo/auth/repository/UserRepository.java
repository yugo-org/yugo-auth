package com.yugo.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.yugo.auth.entity.User;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);

    @Modifying
    @Query(value = """
            UPDATE users
            SET phone_verified = CASE
                    WHEN verification_status IN ('PHONE_VERIFIED', 'FULLY_VERIFIED') THEN TRUE
                    ELSE COALESCE(phone_verified, FALSE)
                END,
                email_verified = CASE
                    WHEN verification_status IN ('EMAIL_VERIFIED', 'FULLY_VERIFIED') THEN TRUE
                    ELSE COALESCE(email_verified, FALSE)
                END,
                kyc_status = CASE
                    WHEN verification_status IN ('IDENTITY_VERIFIED', 'FULLY_VERIFIED') THEN 'APPROVED'
                    WHEN kyc_status IS NULL THEN 'NOT_SUBMITTED'
                    ELSE kyc_status
                END
            WHERE verification_status IS NOT NULL
            """, nativeQuery = true)
    int backfillLegacyVerificationColumns();
}
