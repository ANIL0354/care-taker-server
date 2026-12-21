package com.careride.booking.repository;

import com.careride.booking.entity.Booking;
import com.careride.booking.entity.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCaretaker_EmailOrderByCreatedAtDesc(String email);

    @EntityGraph(attributePaths = {"caretaker", "hospital"})
    List<Booking> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"caretaker"})
    @Query("select b from Booking b left join fetch b.hospital where b.id = :id")
    Optional<Booking> findDetailedById(@Param("id") Long id);

    Optional<Booking> findByIdAndCaretaker_Email(Long id, String email);

    @EntityGraph(attributePaths = {"caretaker", "hospital"})
    @Query("select b from Booking b where lower(b.assignedTo) in (lower(:name), lower(:email)) order by b.createdAt desc")
    List<Booking> findAssignedToPartner(@Param("name") String name, @Param("email") String email);

    @EntityGraph(attributePaths = {"caretaker", "hospital"})
    @Query("select b from Booking b where b.id = :id and (lower(b.assignedTo) = lower(:name) or lower(b.assignedTo) = lower(:email))")
    Optional<Booking> findAssignedByIdToPartner(
            @Param("id") Long id, @Param("name") String name, @Param("email") String email);

    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, LocalDateTime cutoff);
}
