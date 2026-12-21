package com.careride.booking.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Employee assignment request")
public record AssignOrderRequest(
        @Schema(description = "Name of the employee to assign", example = "Ravi Kumar")
        @NotBlank(message = "Assigned employee is required")
        @Size(max = 100, message = "Assigned employee must be at most 100 characters")
        String assignedTo
) {
}
