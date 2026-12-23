package com.careride.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Create a partner account")
public record CreatePartnerRequest(
        @Schema(description = "Partner login email", example = "partner@example.com")
        @NotBlank @Email String email,
        @Schema(description = "Temporary password with at least 8 characters", example = "Partner@123", minLength = 8)
        @NotBlank @Size(min = 8) String password,
        @Schema(description = "Display name. Defaults to the email prefix when omitted", example = "Ravi Kumar")
        @Size(max = 100) String name,
        @Schema(description = "10-digit phone number", example = "9876543210")
        @Pattern(regexp = "\\d{10}", message = "Phone must be a 10-digit number") String phone
) {
}
