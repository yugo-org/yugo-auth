package com.yugo.auth.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.NoArgsConstructor;
import com.yugo.auth.entity.enums.OtpType;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OtpRequest {
    @NotBlank
    private String recipient;

    @NotNull
    private OtpType type;
}
