package project.yugo.auth.dto.request;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Authentication request data")
public class AuthRequest {
    @Schema(description = "User's phone number", example = "1234567890")
    @NotBlank
    private String phone;

    @Schema(description = "User's password", example = "password123")
    @NotBlank
    private String password;
}
