package project.yugo.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import project.yugo.auth.entity.enums.OtpType;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OtpVerifyRequest {
    @NotBlank
    private String recipient;

    @NotBlank
    private String code;

    @NotNull
    private OtpType type;
}
