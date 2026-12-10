package com.careride.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simple operation result message")
public record MessageResponse(
        @Schema(description = "Human readable status message", example = "Password reset OTP sent")
        String message
) {
}
