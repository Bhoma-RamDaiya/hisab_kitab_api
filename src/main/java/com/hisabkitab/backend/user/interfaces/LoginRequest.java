package com.hisabkitab.backend.user.interfaces;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    private String email;
    private String phoneNumber;
    private String username;
    @NotBlank(message = "Password is required")
    private String password;
}
