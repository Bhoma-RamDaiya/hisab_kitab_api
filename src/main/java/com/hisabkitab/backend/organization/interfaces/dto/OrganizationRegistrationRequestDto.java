package com.hisabkitab.backend.organization.interfaces.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class OrganizationRegistrationRequestDto {

    @NotBlank(message = "Organization name is required")
    private String organizationName;

    @NotBlank(message = "Owner name is required")
    private String ownerName;

    @NotBlank(message = "PAN number is required")
    private String panNumber;

    private String gstNumber;

//    @NotBlank(message = "Aadhaar number is required")
    private String aadhaarNumber;

    @NotBlank(message = "Mobile number is required")
    @Pattern(
            regexp = "^[6-9]\\d{9}$",
            message = "Invalid mobile number"
    )
    private String mobileNumber;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;


    @Email(message = "Invalid email format")
    private String alterEmail;

    @Pattern(
            regexp = "^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$",
            message = "Invalid website URL"
    )
    private String website;

    private String alterMobileNumber;

    @NotBlank(message = "Business address is required")
    private String address;
    @NotBlank(message = "city is required")
    private String city;

    @NotNull(message = "State is required")
    private Long stateId;

    @NotNull(message = "Country is required")
    private Long countryId;
}
