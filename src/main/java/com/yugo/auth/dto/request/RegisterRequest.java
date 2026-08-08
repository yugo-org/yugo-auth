package com.yugo.auth.dto.request;


import com.yugo.common.enums.UserType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.yugo.auth.entity.enums.OtpType;
import com.yugo.auth.entity.enums.Role;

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
    /**
     * Ignored at registration — kept only so older app builds don't fail validation.
     * Concessions are granted by verification review, never by self-declaration.
     */
    @io.swagger.v3.oas.annotations.media.Schema(hidden = true)
    private UserType userType = UserType.REGULAR;
    private OtpType otpType = OtpType.PHONE;
    private String otpCode;
}
