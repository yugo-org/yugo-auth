package com.yugo.auth.dto.request;

import com.yugo.auth.entity.enums.OrgType;
import lombok.Data;

@Data
public class OrgFilterRequest {
    private String name;        // partial
    private String regNumber;   // partial
    private OrgType type;       // exact
    private Boolean active;     // exact
}
