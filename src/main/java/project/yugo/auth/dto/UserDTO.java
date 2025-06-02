package project.yugo.auth.dto;


import lombok.Data;
import project.yugo.auth.entity.enums.UserType;
import project.yugo.auth.entity.enums.Role;

@Data
public class UserDTO {
    private String fullName;
    private String email;
    private String phone;
    private Role role;
    private UserType userType;
    private boolean isVerified;
}
