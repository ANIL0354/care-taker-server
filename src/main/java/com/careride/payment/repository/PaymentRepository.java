package com.careride.payment.repository;

import com.careride.payment.entity.Payment;
import com.careride.payment.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("""
            select p from Payment p
            join fetch p.booking b
            join fetch b.caretaker
            where p.razorpayOrderId = :orderId
            """)
    Optional<Payment> findByRazorpayOrderIdWithBooking(@Param("orderId") String orderId);

    boolean existsByBooking_IdAndStatus(Long bookingId, PaymentStatus status);

    @Query("select p.booking.id from Payment p where p.status = :status and p.booking.id in :bookingIds")
    Set<Long> findBookingIdsByStatusAndBookingIdIn(
            @Param("status") PaymentStatus status, @Param("bookingIds") Collection<Long> bookingIds);
}
