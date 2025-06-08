package project.yugo.auth.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserResponse {
    private UUID id;
    private String fullName;
    private String phone;
    private String role;
    private String userType;
    private boolean phoneVerified;
    private boolean emailVerified;
    private boolean isActive;


}
