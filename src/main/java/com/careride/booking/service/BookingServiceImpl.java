package com.careride.booking.service;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.PendingBooking;
import com.careride.booking.dto.PaymentMode;
import com.careride.booking.dto.RideRequest;
import com.careride.booking.dto.RideResponse;
import com.careride.booking.entity.Booking;
import com.careride.booking.entity.BookingStatus;
import com.careride.booking.entity.Direction;
import com.careride.booking.entity.Ride;
import com.careride.booking.entity.RideStatus;
import com.careride.booking.mapper.BookingMapper;
import com.careride.booking.mapper.RideMapper;
import com.careride.booking.repository.BookingRepository;
import com.careride.booking.repository.RideRepository;
import com.careride.common.exception.ResourceNotFoundException;
import com.careride.common.exception.SlotFullException;
import com.careride.hospital.entity.Hospital;
import com.careride.hospital.repository.HospitalRepository;
import com.careride.payment.entity.PaymentStatus;
import com.careride.payment.repository.PaymentRepository;
import com.careride.slot.entity.TimeSlot;
import com.careride.slot.repository.TimeSlotRepository;
import com.careride.user.entity.User;
import com.careride.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final BigDecimal FARE_PER_TWO_HOUR_RIDE = new BigDecimal("800.00");
    private static final BigDecimal FARE_PER_KM = new BigDecimal("20.00");

    private final BookingRepository bookingRepository;
    private final RideRepository rideRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final HospitalRepository hospitalRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final BookingMapper bookingMapper;
    private final RideMapper rideMapper;

    @Override
    @Transactional
    public PendingBooking createPending(String caretakerEmail, BookingRequest request) {
        List<RideRequest> requestedRides = validateRides(request);
        User caretaker = userRepository.findByEmail(caretakerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Caretaker not found"));
        Hospital hospital = null;
        if (request.hospitalId() != null) {
            hospital = hospitalRepository.findById(request.hospitalId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        }

        Map<Long, TimeSlot> slots = reserveSlots(caretakerEmail, requestedRides);
        List<RideRequest> rides = request.rides();

        BigDecimal distanceKm = distanceKm(
                request.patientLatitude(), request.patientLongitude(),
                request.dropLatitude(), request.dropLongitude());
        BigDecimal distanceFare = FARE_PER_KM.multiply(distanceKm);
        BigDecimal perRideFare = FARE_PER_TWO_HOUR_RIDE.add(distanceFare);
        BigDecimal totalFare = perRideFare.multiply(BigDecimal.valueOf(rides.size()))
                .setScale(0, RoundingMode.CEILING);
        Booking booking = bookingRepository.save(Booking.builder()
                .caretaker(caretaker)
                .hospital(hospital)
                .patientName(request.patientName())
                .patientPhone(request.patientPhone())
                .homeAddress(request.homeAddress())
                .houseAddress(request.houseAddress())
                .patientLatitude(request.patientLatitude())
                .patientLongitude(request.patientLongitude())
                .dropAddress(request.dropAddress())
                .dropHouseAddress(request.dropHouseAddress())
                .dropLatitude(request.dropLatitude())
                .dropLongitude(request.dropLongitude())
                .totalFare(totalFare)
                .mobilityNeed(request.mobilityNeed())
                .notes(request.notes())
                .status(BookingStatus.PENDING_PAYMENT)
                .createdAt(LocalDateTime.now())
                .build());

        for (RideRequest rideRequest : rides) {
            rideRepository.save(Ride.builder()
                    .booking(booking)
                    .direction(rideRequest.direction())
                    .slot(slots.get(rideRequest.slotId()))
                    .status(RideStatus.PENDING_PAYMENT)
                    .build());
        }

        String placeName = hospital != null ? hospital.getName() : request.dropAddress();
        return new PendingBooking(booking.getId(), totalFare, placeName,
                request.patientName(), request.patientPhone());
    }

    @Override
    @Transactional
    public BookingResponse confirmPaid(Long bookingId) {
        Booking booking = bookingRepository.findDetailedById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return confirm(booking);
    }

    @Override
    @Transactional
    public BookingResponse confirmCash(String caretakerEmail, BookingRequest request) {
        PendingBooking pending = createPending(caretakerEmail, request);
        Booking booking = bookingRepository.findDetailedById(pending.id())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return confirm(booking);
    }

    @Override
    @Transactional
    public void cancelPending(String caretakerEmail, Long bookingId) {
        Booking booking = bookingRepository.findByIdAndCaretaker_Email(bookingId, caretakerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        cancel(booking);
    }

    @Override
    @Transactional
    public void releasePending(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        cancel(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> listForCaretaker(String caretakerEmail) {
        return toResponses(bookingRepository.findByCaretaker_EmailOrderByCreatedAtDesc(caretakerEmail));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> listAllForAdmin() {
        return toResponses(bookingRepository.findAllByOrderByCreatedAtDesc());
    }

    @Override
    @Transactional
    public BookingResponse assignOrder(Long bookingId, String assignedTo) {
        Booking booking = findBooking(bookingId);
        booking.setAssignedTo(assignedTo.trim());
        bookingRepository.save(booking);
        return toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse updateOrderStatus(Long bookingId, BookingStatus status) {
        Booking booking = findBooking(bookingId);
        booking.setStatus(status);
        bookingRepository.save(booking);
        return toResponse(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> listAssignedForPartner(String partnerEmail) {
        User partner = findPartner(partnerEmail);
        return toResponses(bookingRepository.findAssignedToPartner(partner.getName(), partner.getEmail()));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getAssignedForPartner(String partnerEmail, Long bookingId) {
        User partner = findPartner(partnerEmail);
        Booking booking = bookingRepository.findAssignedByIdToPartner(
                        bookingId, partner.getName(), partner.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return toResponse(booking);
    }

    static BigDecimal distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double km = 2 * 6371.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
    }

    static BigDecimal distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double km = 2 * 6371.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return BigDecimal.valueOf(km).setScale(2, RoundingMode.HALF_UP);
    }

    private List<RideRequest> validateRides(BookingRequest request) {
        List<RideRequest> requestedRides = request.rides();
        if (requestedRides == null || requestedRides.isEmpty() || requestedRides.size() > 2) {
            throw new IllegalArgumentException("A booking must have one or two rides");
        }

        Set<Direction> directions = requestedRides.stream()
                .map(RideRequest::direction)
                .collect(Collectors.toSet());
        if (directions.size() != requestedRides.size()) {
            throw new IllegalArgumentException("The two rides must have different directions");
        }

        Set<Long> slotIds = new LinkedHashSet<>();
        for (RideRequest rideRequest : requestedRides) {
            if (!slotIds.add(rideRequest.slotId())) {
                throw new IllegalArgumentException("A caretaker cannot book two rides in the same slot");
            }
        }
        return requestedRides;
    }

    private Map<Long, TimeSlot> reserveSlots(String caretakerEmail, List<RideRequest> requestedRides) {
        Set<Long> slotIds = new LinkedHashSet<>();
        for (RideRequest rideRequest : requestedRides) {
            slotIds.add(rideRequest.slotId());
        }

        LocalDateTime now = LocalDateTime.now();
        Map<Long, TimeSlot> slots = new LinkedHashMap<>();
        for (Long slotId : slotIds) {
            TimeSlot slot = timeSlotRepository.findById(slotId)
                    .orElseThrow(() -> new ResourceNotFoundException("Slot not found: " + slotId));
            if (!slot.getStartTime().isAfter(now)) {
                throw new IllegalArgumentException("Slot has already started");
            }
            if (rideRepository.existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(
                    slotId, caretakerEmail, RideStatus.CANCELLED)) {
                throw new IllegalArgumentException("You already have a ride in this slot");
            }
            slots.put(slotId, slot);
        }

        Set<Direction> directions = requestedRides.stream()
                .map(RideRequest::direction)
                .collect(Collectors.toSet());
        if (directions.contains(Direction.HOME_TO_HOSPITAL) && directions.contains(Direction.HOSPITAL_TO_HOME)) {
            RideRequest outbound = requestedRides.stream()
                    .filter(rideRequest -> rideRequest.direction() == Direction.HOME_TO_HOSPITAL)
                    .findFirst()
                    .orElseThrow();
            RideRequest inbound = requestedRides.stream()
                    .filter(rideRequest -> rideRequest.direction() == Direction.HOSPITAL_TO_HOME)
                    .findFirst()
                    .orElseThrow();
            TimeSlot outboundSlot = slots.get(outbound.slotId());
            TimeSlot inboundSlot = slots.get(inbound.slotId());
            if (!inboundSlot.getStartTime().isAfter(outboundSlot.getEndTime())) {
                throw new IllegalArgumentException("Return slot must start after the pickup slot ends");
            }
        }

        for (Long slotId : slotIds) {
            int updated = timeSlotRepository.incrementBookedCount(slotId);
            if (updated == 0) {
                throw new SlotFullException("Slot is full: " + slotId);
            }
        }
        return slots;
    }

    private BookingResponse confirm(Booking booking) {
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            return toResponse(booking);
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalArgumentException("Booking " + booking.getId() + " is not awaiting payment");
        }

        List<Ride> rides = rideRepository.findByBooking_Id(booking.getId());
        for (Ride ride : rides) {
            ride.setStatus(RideStatus.CONFIRMED);
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        return toResponse(booking, rides);
    }

    private void cancel(Booking booking) {
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            return;
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalArgumentException("Only bookings awaiting payment can be cancelled");
        }

        List<Ride> rides = rideRepository.findByBooking_Id(booking.getId());
        for (Ride ride : rides) {
            ride.setStatus(RideStatus.CANCELLED);
            timeSlotRepository.decrementBookedCount(ride.getSlot().getId());
        }
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }

    private Booking findBooking(Long bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
    }

    private User findPartner(String email) {
        String normalized = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));
    }

    private List<BookingResponse> toResponses(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return List.of();
        }

        List<Long> bookingIds = bookings.stream().map(Booking::getId).toList();
        Map<Long, List<RideResponse>> ridesByBooking = rideRepository.findAllByBookingIds(bookingIds).stream()
                .collect(Collectors.groupingBy(
                        ride -> ride.getBooking().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(rideMapper::toResponse, Collectors.toList())));
        Set<Long> prepaidBookingIds = paymentRepository.findBookingIdsByStatusAndBookingIdIn(
                PaymentStatus.PAID, bookingIds);

        return bookings.stream()
                .map(booking -> bookingMapper.toResponse(
                        booking,
                        booking.getHospital() != null ? booking.getHospital().getName() : booking.getDropAddress(),
                        ridesByBooking.getOrDefault(booking.getId(), List.of()),
                        paymentMode(booking.getId(), prepaidBookingIds)))
                .toList();
    }

    private BookingResponse toResponse(Booking booking) {
        return toResponse(booking, rideRepository.findByBooking_Id(booking.getId()));
    }

    private BookingResponse toResponse(Booking booking, List<Ride> rides) {
        List<RideResponse> rideResponses = new ArrayList<>();
        for (Ride ride : rides) {
            rideResponses.add(rideMapper.toResponse(ride));
        }
        String placeName = booking.getHospital() != null ? booking.getHospital().getName() : booking.getDropAddress();
        PaymentMode paymentMode = paymentRepository.existsByBooking_IdAndStatus(booking.getId(), PaymentStatus.PAID)
                ? PaymentMode.PREPAID
                : PaymentMode.COLLECT;
        return bookingMapper.toResponse(booking, placeName, rideResponses, paymentMode);
    }

    private PaymentMode paymentMode(Long bookingId, Set<Long> prepaidBookingIds) {
        return prepaidBookingIds.contains(bookingId) ? PaymentMode.PREPAID : PaymentMode.COLLECT;
    }
}
