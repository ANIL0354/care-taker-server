package com.careride.payment.dto;

import com.careride.booking.entity.BookingStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Razorpay order created for a booking awaiting payment")
public record PaymentOrderResponse(
        @Schema(description = "Booking ID created in PENDING_PAYMENT state", example = "100")
        Long bookingId,
        @Schema(description = "Razorpay order ID", example = "order_MgXb2KpQ9tYz1a")
        String razorpayOrderId,
        @Schema(description = "Razorpay publishable key ID", example = "rzp_test_xxxxxxxxxxxx")
        String razorpayKeyId,
        @Schema(description = "Amount in the smallest currency unit (paise)", example = "80000")
        long amount,
        @Schema(description = "ISO currency code", example = "INR")
        String currency,
        @Schema(description = "Business name shown in checkout", example = "CareRide")
        String companyName,
        @Schema(description = "Checkout description", example = "CareRide booking #100")
        String description,
        @Schema(description = "Patient name used to prefill checkout", example = "Asha Verma")
        String patientName,
        @Schema(description = "Patient phone used to prefill checkout", example = "9876543211")
        String patientPhone,
        @Schema(description = "Total booking fare", example = "800.00")
        BigDecimal totalFare,
        @Schema(description = "Booking status", example = "PENDING_PAYMENT")
        BookingStatus status
) {
}
