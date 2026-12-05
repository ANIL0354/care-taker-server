package com.careride.payment.repository;

import com.careride.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("""
            select p from Payment p
            join fetch p.booking b
            join fetch b.caretaker
            where p.razorpayOrderId = :orderId
            """)
    Optional<Payment> findByRazorpayOrderIdWithBooking(@Param("orderId") String orderId);
}
