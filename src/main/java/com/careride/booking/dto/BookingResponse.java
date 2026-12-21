package com.careride.booking.dto;

import com.careride.booking.entity.BookingStatus;
import com.careride.booking.entity.MobilityNeed;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Booking confirmation response")
public record BookingResponse(
        @Schema(description = "Booking ID", example = "1")
        Long id,
        @Schema(description = "Hospital name (legacy)", example = "City General Hospital")
        String hospitalName,
        @Schema(description = "Patient name", example = "Asha Verma")
        String patientName,
        @Schema(description = "Patient phone number", example = "9876543211")
        String patientPhone,
        @Schema(description = "Pickup area or landmark address", example = "Sector 12, Chandigarh")
        String homeAddress,
        @Schema(description = "Pickup house address", example = "House 245, Block C, Sector 12")
        String houseAddress,
        @Schema(description = "Pickup latitude", example = "30.7415")
        Double patientLatitude,
        @Schema(description = "Pickup longitude", example = "76.7685")
        Double patientLongitude,
        @Schema(description = "Drop area or landmark address", example = "PGI, Sector 12, Chandigarh")
        String dropAddress,
        @Schema(description = "Drop house/building address", example = "Gate 2, PGI")
        String dropHouseAddress,
        @Schema(description = "Drop latitude", example = "30.7670")
        Double dropLatitude,
        @Schema(description = "Drop longitude", example = "76.7750")
        Double dropLongitude,
        @Schema(description = "Total fare at ₹800 per 2-hour ride", example = "800.00")
        BigDecimal totalFare,
        @Schema(description = "Mobility requirement", example = "WALKING")
        MobilityNeed mobilityNeed,
        @Schema(description = "Booked ride legs")
        List<RideResponse> rides,
        @Schema(description = "Booking status", example = "CONFIRMED")
        BookingStatus status,
        @Schema(description = "Booking notes", example = "Need wheelchair assistance")
        String notes,
        @Schema(description = "Booking creation timestamp", example = "2026-11-28T07:30:00")
        LocalDateTime createdAt,
        @Schema(description = "Employee assigned to the booking", example = "Ravi Kumar")
        String assignedTo,
        @Schema(description = "Whether the fare was prepaid through Razorpay or must be collected from the customer", example = "PREPAID")
        PaymentMode paymentMode
) {
}
