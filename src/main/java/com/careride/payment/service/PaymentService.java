package com.careride.payment.service;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.payment.dto.PaymentOrderResponse;
import com.careride.payment.dto.VerifyPaymentRequest;

public interface PaymentService {

    PaymentOrderResponse createOrder(String caretakerEmail, BookingRequest request);

    BookingResponse verify(String caretakerEmail, VerifyPaymentRequest request);

    void cancel(String caretakerEmail, Long bookingId);

    void handleWebhook(String payload, String signature);
}
