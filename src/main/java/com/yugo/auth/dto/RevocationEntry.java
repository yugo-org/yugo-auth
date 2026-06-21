package com.yugo.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class RevocationEntry {
    private UUID userId;
    private UUID holdId;
    private String reason;
    private Instant revokedAt;
}
