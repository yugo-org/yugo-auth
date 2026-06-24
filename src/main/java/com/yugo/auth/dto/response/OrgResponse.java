package com.yugo.auth.dto.response;

import com.yugo.auth.entity.enums.OrgType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class OrgResponse {
    private UUID id;
    private String name;
    private OrgType type;
    private String regNumber;
    private String phone;
    private String address;
    private boolean active;
    private int memberCount;
    private Instant createdAt;
}
