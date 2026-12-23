package com.careride.payment.service;

import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.PaymentMode;
import com.careride.booking.entity.Booking;
import com.careride.booking.entity.BookingStatus;
import com.careride.booking.service.BookingService;
import com.careride.common.exception.PaymentVerificationException;
import com.careride.payment.config.RazorpayProperties;
import com.careride.payment.dto.VerifyPaymentRequest;
import com.careride.payment.entity.Payment;
import com.careride.payment.entity.PaymentStatus;
import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    private static final String EMAIL = "caretaker@example.com";
    private static final String SECRET = "test_key_secret";
    private static final String ORDER_ID = "order_test_1";
    private static final String PAYMENT_ID = "pay_test_1";
    private static final Long BOOKING_ID = 100L;

    @Mock
    private PaymentStore paymentStore;
    @Mock
    private BookingService bookingService;

    private PaymentServiceImpl service;

    @BeforeEach
    void setUp() {
        RazorpayProperties properties = new RazorpayProperties(
                "rzp_test_key", SECRET, "webhook_secret", "INR", "CareRide", 20);
        service = new PaymentServiceImpl(properties, paymentStore, bookingService);
    }

    @Test
    void verifiesSignatureAndConfirmsBooking() {
        Booking booking = booking();
        Payment payment = Payment.builder()
                .id(1L)
                .booking(booking)
                .razorpayOrderId(ORDER_ID)
                .status(PaymentStatus.CREATED)
                .build();
        BookingResponse confirmed = confirmedResponse();
        String signature = hmacHex(ORDER_ID + "|" + PAYMENT_ID, SECRET);

        when(paymentStore.findWithBooking(ORDER_ID)).thenReturn(Optional.of(payment));
        when(bookingService.confirmPaid(BOOKING_ID)).thenReturn(confirmed);

        BookingResponse result = service.verify(EMAIL,
                new VerifyPaymentRequest(BOOKING_ID, ORDER_ID, PAYMENT_ID, signature));

        assertThat(result).isSameAs(confirmed);
        verify(bookingService).confirmPaid(BOOKING_ID);
        verify(paymentStore).markPaid(ORDER_ID, PAYMENT_ID, signature);
    }

    @Test
    void rejectsTamperedSignature() {
        Payment payment = Payment.builder()
                .id(1L)
                .booking(booking())
                .razorpayOrderId(ORDER_ID)
                .status(PaymentStatus.CREATED)
                .build();
        when(paymentStore.findWithBooking(ORDER_ID)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service.verify(EMAIL,
                new VerifyPaymentRequest(BOOKING_ID, ORDER_ID, PAYMENT_ID, "deadbeef")))
                .isInstanceOf(PaymentVerificationException.class)
                .hasMessage("Payment signature verification failed");

        verify(paymentStore).markFailed(ORDER_ID, "Signature verification failed");
        verify(bookingService, never()).confirmPaid(any());
    }

    @Test
    void rejectsPaymentForAnotherCaretaker() {
        Payment payment = Payment.builder()
                .id(1L)
                .booking(booking())
                .razorpayOrderId(ORDER_ID)
                .status(PaymentStatus.CREATED)
                .build();
        when(paymentStore.findWithBooking(ORDER_ID)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service.verify("someone-else@example.com",
                new VerifyPaymentRequest(BOOKING_ID, ORDER_ID, PAYMENT_ID, "signature")))
                .isInstanceOf(PaymentVerificationException.class)
                .hasMessage("Payment does not belong to this user");

        verify(bookingService, never()).confirmPaid(any());
    }

    private Booking booking() {
        User caretaker = User.builder()
                .id(1L)
                .name("Rahul Verma")
                .email(EMAIL)
                .phone("9876543210")
                .password("hash")
                .role(Role.CARETAKER)
                .build();
        return Booking.builder()
                .id(BOOKING_ID)
                .caretaker(caretaker)
                .status(BookingStatus.PENDING_PAYMENT)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private BookingResponse confirmedResponse() {
        return new BookingResponse(BOOKING_ID, "City General Hospital", "Asha Verma", "9876543211",
                "12 Main Street", "House 12", 30.7415, 76.7685,
                "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                new java.math.BigDecimal("800.00"),
                com.careride.booking.entity.MobilityNeed.WALKING, java.util.List.of(),
                BookingStatus.CONFIRMED, null, LocalDateTime.now(), null,
                com.careride.booking.dto.PaymentMode.PREPAID);
    }

    private String hmacHex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
