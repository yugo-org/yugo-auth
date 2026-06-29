package com.yugo.auth.repository;

import com.yugo.auth.entity.OrgMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrgMemberRepository extends JpaRepository<OrgMember, UUID> {
    Optional<OrgMember> findByUserIdAndActiveTrue(UUID userId);
    List<OrgMember> findByOrgIdAndActiveTrue(UUID orgId);
    boolean existsByOrgIdAndUserIdAndActiveTrue(UUID orgId, UUID userId);
    Optional<OrgMember> findByOrgIdAndUserId(UUID orgId, UUID userId);

    // MemberRepository — add this
    @Query("SELECT m.orgId, COUNT(m) FROM OrgMember m WHERE m.orgId IN :orgIds AND m.active = true GROUP BY m.orgId")
    List<Object[]> countActiveByOrgIds(@Param("orgIds") Collection<UUID> orgIds);
}
