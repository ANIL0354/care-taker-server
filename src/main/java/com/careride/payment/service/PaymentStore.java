package com.careride.payment.service;

import com.careride.booking.entity.Booking;
import com.careride.booking.repository.BookingRepository;
import com.careride.payment.entity.Payment;
import com.careride.payment.entity.PaymentStatus;
import com.careride.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
class PaymentStore {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;

    @Transactional
    public void create(Long bookingId, String razorpayOrderId, BigDecimal amount, String currency) {
        Booking booking = bookingRepository.getReferenceById(bookingId);
        LocalDateTime now = LocalDateTime.now();
        paymentRepository.save(Payment.builder()
                .booking(booking)
                .razorpayOrderId(razorpayOrderId)
                .amount(amount)
                .currency(currency)
                .status(PaymentStatus.CREATED)
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    @Transactional(readOnly = true)
    public Optional<Payment> findWithBooking(String razorpayOrderId) {
        return paymentRepository.findByRazorpayOrderIdWithBooking(razorpayOrderId);
    }

    @Transactional
    public void markPaid(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {
        paymentRepository.findByRazorpayOrderIdWithBooking(razorpayOrderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PAID) {
                return;
            }
            payment.setRazorpayPaymentId(razorpayPaymentId);
            payment.setRazorpaySignature(razorpaySignature);
            payment.setStatus(PaymentStatus.PAID);
            payment.setFailureReason(null);
            payment.setUpdatedAt(LocalDateTime.now());
        });
    }

    @Transactional
    public void markFailed(String razorpayOrderId, String reason) {
        paymentRepository.findByRazorpayOrderIdWithBooking(razorpayOrderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.PAID) {
                return;
            }
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(reason);
            payment.setUpdatedAt(LocalDateTime.now());
        });
    }

    @Transactional
    public void markCancelled(String razorpayOrderId) {
        paymentRepository.findByRazorpayOrderIdWithBooking(razorpayOrderId).ifPresent(payment -> {
            if (payment.getStatus() != PaymentStatus.CREATED) {
                return;
            }
            payment.setStatus(PaymentStatus.CANCELLED);
            payment.setUpdatedAt(LocalDateTime.now());
        });
    }
}
