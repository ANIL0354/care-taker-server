package com.careride.booking.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Summary of a booking created while waiting for payment")
public record PendingBooking(
        Long id,
        BigDecimal totalFare,
        String hospitalName,
        String patientName,
        String patientPhone
) {
}
