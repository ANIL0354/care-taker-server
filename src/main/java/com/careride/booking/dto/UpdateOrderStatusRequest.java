package com.careride.booking.dto;

import com.careride.booking.entity.BookingStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Booking status update request")
public record UpdateOrderStatusRequest(
        @Schema(description = "New booking status", example = "CONFIRMED")
        @NotNull(message = "Status is required")
        BookingStatus status
) {
}
