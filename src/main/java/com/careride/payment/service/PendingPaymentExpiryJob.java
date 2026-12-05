package com.careride.payment.service;

import com.careride.booking.entity.Booking;
import com.careride.booking.entity.BookingStatus;
import com.careride.booking.repository.BookingRepository;
import com.careride.booking.service.BookingService;
import com.careride.payment.config.RazorpayProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class PendingPaymentExpiryJob {

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final RazorpayProperties properties;

    @Scheduled(fixedDelayString = "${razorpay.expiry-scan-ms:300000}", initialDelayString = "60000")
    public void expireAbandonedBookings() {
        long ttlMinutes = properties.pendingTtlMinutes() > 0 ? properties.pendingTtlMinutes() : 20;
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(ttlMinutes);
        List<Booking> stale = bookingRepository.findByStatusAndCreatedAtBefore(BookingStatus.PENDING_PAYMENT, cutoff);
        for (Booking booking : stale) {
            try {
                bookingService.releasePending(booking.getId());
                log.info("Released abandoned pending booking {}", booking.getId());
            } catch (RuntimeException ex) {
                log.warn("Could not release abandoned pending booking {}: {}", booking.getId(), ex.getMessage());
            }
        }
    }
}
