package com.careride.booking.dto;

import com.careride.booking.entity.MobilityNeed;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(description = "Booking request for one-way or round-trip patient transport")
public record BookingRequest(
        @Schema(description = "Optional hospital ID (legacy flow)", example = "1")
        Long hospitalId,
        @Schema(description = "Patient name", example = "Asha Verma")
        @NotBlank String patientName,
        @Schema(description = "Patient 10-digit phone number", example = "9876543211")
        @NotBlank @Pattern(regexp = "\\d{10}", message = "Patient phone must be a 10-digit number") String patientPhone,
        @Schema(description = "Pickup area or landmark address", example = "Sector 12, Chandigarh")
        @NotBlank String homeAddress,
        @Schema(description = "Pickup house address", example = "House 245, Block C, Sector 12")
        @NotBlank String houseAddress,
        @Schema(description = "Pickup latitude", example = "30.7415")
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double patientLatitude,
        @Schema(description = "Pickup longitude", example = "76.7685")
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double patientLongitude,
        @Schema(description = "Drop area or landmark address", example = "PGI, Sector 12, Chandigarh")
        @NotBlank String dropAddress,
        @Schema(description = "Drop house/building address", example = "Gate 2, PGI")
        @NotBlank String dropHouseAddress,
        @Schema(description = "Drop latitude", example = "30.7670")
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double dropLatitude,
        @Schema(description = "Drop longitude", example = "76.7750")
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double dropLongitude,
        @Schema(description = "Patient mobility requirement", example = "WALKING")
        @NotNull MobilityNeed mobilityNeed,
        @Schema(description = "Optional booking notes", example = "Need wheelchair assistance")
        String notes,
        @Schema(description = "Ride legs: 1 for one-way, 2 for round trip. Return slot must start after pickup slot ends.")
        @NotNull @Size(min = 1, max = 2) List<@Valid RideRequest> rides
) {
}
