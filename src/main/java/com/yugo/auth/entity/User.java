package com.yugo.auth.entity;

import com.yugo.common.enums.KycStatus;
import com.yugo.common.enums.UserType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.yugo.auth.entity.enums.Role;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "user_id", unique = true, nullable = false)
    private UUID id;

    @Column(nullable = false, unique = true, length = 15)
    private String phone;

    @Column(unique = true)
    private String email;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(nullable = false, name = "password_hash")
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.PASSENGER;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 20)
    @Builder.Default
    private UserType userType = UserType.REGULAR;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @ColumnDefault("false")
    @Column(name = "phone_verified", nullable = false)
    private boolean phoneVerified = false;

    @ColumnDefault("false")
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Enumerated(EnumType.STRING)
    @ColumnDefault("'NOT_SUBMITTED'")
    @Column(name = "kyc_status", length = 20, nullable = false)
    private KycStatus kycStatus = KycStatus.NOT_SUBMITTED;

    @Column(name = "failed_verification_attempts", nullable = false)
    private int failedVerificationAttempts = 0;

    @Column(name = "verification_lock_until")
    private LocalDateTime verificationLockUntil;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL)
    private Set<UserDocument> documents = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
