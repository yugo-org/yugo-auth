package com.yugo.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUserProfileRequest {

    @Size(max = 100)
    private String fullName;

    @Email
    private String email;

    @Size(max = 1000)
    private String avatarUrl;
}
