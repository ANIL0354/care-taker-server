package com.careride.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Payment details returned by Razorpay Checkout after a successful payment")
public record VerifyPaymentRequest(
        @Schema(description = "Booking ID that was being paid for", example = "100")
        @NotNull Long bookingId,
        @Schema(description = "Razorpay order ID", example = "order_MgXb2KpQ9tYz1a")
        @NotBlank String razorpayOrderId,
        @Schema(description = "Razorpay payment ID", example = "pay_MgXb3LqR0uZa2b")
        @NotBlank String razorpayPaymentId,
        @Schema(description = "Razorpay checkout signature", example = "5d3e...")
        @NotBlank String razorpaySignature
) {
}
