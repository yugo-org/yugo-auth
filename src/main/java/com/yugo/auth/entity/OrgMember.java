package com.yugo.auth.entity;

import com.yugo.auth.entity.enums.OrgRole;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "org_members",
       uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "user_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrgMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "org_id", nullable = false)
    private UUID orgId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "org_role", nullable = false, length = 20)
    private OrgRole orgRole;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "joined_at", updatable = false)
    @Builder.Default
    private Instant joinedAt = Instant.now();
}
