package com.careride.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request to send a password reset OTP to an email address")
public record ForgotPasswordRequest(
        @Schema(description = "Registered email address", example = "rahul@example.com")
        @NotBlank @Email String email
) {
}
