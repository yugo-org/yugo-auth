package project.yugo.auth.dto.request;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import project.yugo.auth.entity.enums.OtpType;
import project.yugo.auth.entity.enums.Role;
import project.yugo.auth.entity.enums.UserType;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request data for user registration")
public class RegisterRequest {
    @NotBlank(message = "Full name is required")
    private String fullName;
    private String email;
    @NotBlank(message = "Phone number is required")
    private String phone;
    private String password;
    private Role role;
    private UserType userType = UserType.REGULAR;
    private OtpType otpType = OtpType.PHONE;
    private String otpCode;
}
