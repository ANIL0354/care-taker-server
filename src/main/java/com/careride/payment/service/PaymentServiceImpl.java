package com.careride.payment.service;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.PendingBooking;
import com.careride.booking.entity.BookingStatus;
import com.careride.booking.service.BookingService;
import com.careride.common.exception.PaymentGatewayException;
import com.careride.common.exception.PaymentVerificationException;
import com.careride.payment.config.RazorpayProperties;
import com.careride.payment.dto.PaymentOrderResponse;
import com.careride.payment.dto.VerifyPaymentRequest;
import com.careride.payment.entity.Payment;
import com.careride.payment.entity.PaymentStatus;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final Set<String> CAPTURED_EVENTS = Set.of("payment.captured", "order.paid");

    private final RazorpayProperties properties;
    private final PaymentStore paymentStore;
    private final BookingService bookingService;

    @Override
    public PaymentOrderResponse createOrder(String caretakerEmail, BookingRequest request) {
        if (!properties.isConfigured()) {
            throw new PaymentGatewayException(
                    "Payment gateway is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }

        PendingBooking pending = bookingService.createPending(caretakerEmail, request);
        String currency = properties.resolvedCurrency();
        long amountInPaise = toPaise(pending.totalFare());

        try {
            RazorpayClient client = new RazorpayClient(properties.keyId(), properties.keySecret());
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountInPaise);
            orderRequest.put("currency", currency);
            orderRequest.put("receipt", "bk_" + pending.id());
            JSONObject notes = new JSONObject();
            notes.put("bookingId", pending.id());
            notes.put("patientName", pending.patientName());
            orderRequest.put("notes", notes);

            Order order = client.orders.create(orderRequest);
            String razorpayOrderId = order.toJson().getString("id");

            paymentStore.create(pending.id(), razorpayOrderId, pending.totalFare(), currency);

            return new PaymentOrderResponse(
                    pending.id(),
                    razorpayOrderId,
                    properties.keyId(),
                    amountInPaise,
                    currency,
                    properties.resolvedCompanyName(),
                    "CareRide booking #" + pending.id(),
                    pending.patientName(),
                    pending.patientPhone(),
                    pending.totalFare(),
                    BookingStatus.PENDING_PAYMENT);
        } catch (RazorpayException ex) {
            bookingService.releasePending(pending.id());
            throw new PaymentGatewayException("Unable to create Razorpay order: " + ex.getMessage(), ex);
        } catch (RuntimeException ex) {
            bookingService.releasePending(pending.id());
            throw ex;
        }
    }

    @Override
    public BookingResponse verify(String caretakerEmail, VerifyPaymentRequest request) {
        Payment payment = paymentStore.findWithBooking(request.razorpayOrderId())
                .orElseThrow(() -> new PaymentVerificationException("Payment order not found"));

        if (!payment.getBooking().getCaretaker().getEmail().equals(caretakerEmail)) {
            throw new PaymentVerificationException("Payment does not belong to this user");
        }
        if (!payment.getBooking().getId().equals(request.bookingId())) {
            throw new PaymentVerificationException("Booking does not match the payment order");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return bookingService.confirmPaid(request.bookingId());
        }
        if (payment.getStatus() != PaymentStatus.CREATED) {
            throw new PaymentVerificationException("Payment is no longer awaiting confirmation");
        }

        if (!verifyPaymentSignature(request)) {
            paymentStore.markFailed(request.razorpayOrderId(), "Signature verification failed");
            throw new PaymentVerificationException("Payment signature verification failed");
        }

        BookingResponse response;
        try {
            response = bookingService.confirmPaid(request.bookingId());
        } catch (IllegalArgumentException ex) {
            throw new PaymentVerificationException("Booking can no longer be confirmed: " + ex.getMessage());
        }
        paymentStore.markPaid(request.razorpayOrderId(), request.razorpayPaymentId(), request.razorpaySignature());
        return response;
    }

    @Override
    public void cancel(String caretakerEmail, Long bookingId) {
        bookingService.cancelPending(caretakerEmail, bookingId);
    }

    @Override
    public void handleWebhook(String payload, String signature) {
        String webhookSecret = properties.webhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new PaymentVerificationException("Payment webhook secret is not configured");
        }
        if (signature == null || signature.isBlank()) {
            throw new PaymentVerificationException("Missing webhook signature");
        }

        try {
            if (!Utils.verifyWebhookSignature(payload, signature, webhookSecret)) {
                throw new PaymentVerificationException("Invalid webhook signature");
            }
        } catch (RazorpayException ex) {
            throw new PaymentVerificationException("Could not verify webhook signature");
        }

        JSONObject body = new JSONObject(payload);
        String event = body.optString("event", "");
        JSONObject paymentEntity = paymentEntity(body);
        if (paymentEntity == null) {
            log.debug("Ignoring Razorpay webhook without payment entity: event={}", event);
            return;
        }

        String orderId = paymentEntity.optString("order_id", null);
        if (orderId == null || orderId.isBlank()) {
            log.warn("Ignoring Razorpay webhook with no order_id: event={}", event);
            return;
        }

        Payment payment = paymentStore.findWithBooking(orderId).orElse(null);
        if (payment == null) {
            log.warn("Ignoring Razorpay webhook for unknown order: event={}, orderId={}", event, orderId);
            return;
        }
        Long bookingId = payment.getBooking().getId();
        String paymentId = paymentEntity.optString("id", null);

        if (CAPTURED_EVENTS.contains(event)) {
            paymentStore.markPaid(orderId, paymentId, null);
            try {
                bookingService.confirmPaid(bookingId);
            } catch (RuntimeException ex) {
                log.warn("Captured payment {} for order {} could not confirm booking {}: {}",
                        paymentId, orderId, bookingId, ex.getMessage());
            }
        } else if ("payment.failed".equals(event)) {
            String reason = paymentEntity.optString("error_description",
                    paymentEntity.optString("error_reason", "Payment failed"));
            paymentStore.markFailed(orderId, reason);
            try {
                bookingService.releasePending(bookingId);
            } catch (RuntimeException ex) {
                log.warn("Failed payment for order {} could not release booking {}: {}",
                        orderId, bookingId, ex.getMessage());
            }
        }
    }

    private boolean verifyPaymentSignature(VerifyPaymentRequest request) {
        JSONObject attributes = new JSONObject();
        attributes.put("razorpay_order_id", request.razorpayOrderId());
        attributes.put("razorpay_payment_id", request.razorpayPaymentId());
        attributes.put("razorpay_signature", request.razorpaySignature());
        try {
            return Utils.verifyPaymentSignature(attributes, properties.keySecret());
        } catch (RazorpayException ex) {
            throw new PaymentVerificationException("Could not verify payment signature");
        }
    }

    private JSONObject paymentEntity(JSONObject body) {
        JSONObject payload = body.optJSONObject("payload");
        if (payload == null) {
            return null;
        }
        JSONObject payment = payload.optJSONObject("payment");
        return payment == null ? null : payment.optJSONObject("entity");
    }

    private long toPaise(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
