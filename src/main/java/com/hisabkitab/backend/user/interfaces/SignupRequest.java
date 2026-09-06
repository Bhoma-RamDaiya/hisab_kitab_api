package com.hisabkitab.backend.user.interfaces;
import com.hisabkitab.backend.user.domain.Gender;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Date;

@Data
public class SignupRequest {
    @NotBlank(message = "Name is required")
    private String name;

    private String email;

    private String phoneNumber;

    @NotBlank(message = "Password is required")
    private String password;

    private Date dateOfBirth;

    private Gender gender;
}