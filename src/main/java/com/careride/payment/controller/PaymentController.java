package com.careride.payment.controller;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.payment.dto.PaymentOrderResponse;
import com.careride.payment.dto.VerifyPaymentRequest;
import com.careride.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Razorpay payment flow for patient transport bookings")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders")
    @PreAuthorize("hasRole('CARETAKER')")
    @Operation(summary = "Create a Razorpay order",
            description = "Reserves the requested slots, creates a PENDING_PAYMENT booking, and returns a Razorpay order for checkout.")
    public PaymentOrderResponse createOrder(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication,
            @Valid @RequestBody BookingRequest request) {
        return paymentService.createOrder(authentication.getName(), request);
    }

    @PostMapping("/verify")
    @PreAuthorize("hasRole('CARETAKER')")
    @Operation(summary = "Verify a payment and confirm the booking",
            description = "Verifies the Razorpay signature and, on success, marks the booking and rides CONFIRMED.")
    public BookingResponse verify(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication,
            @Valid @RequestBody VerifyPaymentRequest request) {
        return paymentService.verify(authentication.getName(), request);
    }

    @PostMapping("/{bookingId}/cancel")
    @PreAuthorize("hasRole('CARETAKER')")
    @Operation(summary = "Cancel a pending payment",
            description = "Releases the slots reserved for a PENDING_PAYMENT booking. Called when checkout is dismissed.")
    public ResponseEntity<Void> cancel(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication,
            @PathVariable Long bookingId) {
        paymentService.cancel(authentication.getName(), bookingId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/webhook")
    @Operation(summary = "Razorpay webhook",
            description = "Server-to-server webhook. Verifies the X-Razorpay-Signature header and reconciles captured or failed payments.")
    public ResponseEntity<String> webhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok("ok");
    }
}
