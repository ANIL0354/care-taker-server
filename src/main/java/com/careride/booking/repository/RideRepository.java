package com.careride.booking.repository;

import com.careride.booking.entity.Ride;
import com.careride.booking.entity.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RideRepository extends JpaRepository<Ride, Long> {

    boolean existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(Long slotId, String email, RideStatus status);

    List<Ride> findByBooking_Id(Long bookingId);

    @Query("select r from Ride r join fetch r.slot join fetch r.booking where r.booking.id in :bookingIds order by r.slot.startTime")
    List<Ride> findAllByBookingIds(@Param("bookingIds") List<Long> bookingIds);
}
