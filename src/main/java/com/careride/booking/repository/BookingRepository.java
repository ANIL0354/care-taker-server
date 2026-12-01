package com.careride.booking.repository;

import com.careride.booking.entity.Booking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = "hospital")
    List<Booking> findByCaretaker_EmailOrderByCreatedAtDesc(String email);
}
