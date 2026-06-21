package com.yugo.auth.repository;

import com.yugo.auth.entity.RevokedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface RevokedTokenRepository extends JpaRepository<RevokedToken, UUID> {
    List<RevokedToken> findByRevokedAtAfter(Instant since);
    List<RevokedToken> findByUserId(UUID userId);
}
