package com.careride.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request to reset a password using an emailed OTP")
public record ResetPasswordRequest(
        @Schema(description = "Registered email address", example = "rahul@example.com")
        @NotBlank @Email String email,
        @Schema(description = "OTP received over email", example = "123456")
        @NotBlank String otp,
        @Schema(description = "New password with at least 8 characters", example = "NewPassword@123", minLength = 8)
        @NotBlank @Size(min = 8) String newPassword
) {
}
