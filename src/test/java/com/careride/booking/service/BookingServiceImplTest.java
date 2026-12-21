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
import com.careride.booking.entity.MobilityNeed;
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
import com.careride.user.entity.Role;
import com.careride.user.entity.User;
import com.careride.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    private static final String EMAIL = "caretaker@example.com";

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RideRepository rideRepository;
    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private BookingMapper bookingMapper;
    @Mock
    private RideMapper rideMapper;

    @InjectMocks
    private BookingServiceImpl service;

    @Test
    void createsPendingOneWayTripAndReservesSlot() {
        TimeSlot slot = slot(10L, LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(caretaker()));
        when(hospitalRepository.findById(2L)).thenReturn(Optional.of(hospital()));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
        when(rideRepository.existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(10L, EMAIL, RideStatus.CANCELLED)).thenReturn(false);
        when(timeSlotRepository.incrementBookedCount(10L)).thenReturn(1);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });
        when(rideRepository.save(any(Ride.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PendingBooking pending = service.createPending(EMAIL, new BookingRequest(
                2L, "Asha Verma", "9876543210", "12 Main Street", "House 12", 30.7415, 76.7685,
                "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                MobilityNeed.WALKING, "None",
                List.of(new RideRequest(Direction.HOME_TO_HOSPITAL, 10L))));

        assertThat(pending.id()).isEqualTo(100L);
        assertThat(pending.patientName()).isEqualTo("Asha Verma");
        assertThat(pending.hospitalName()).isEqualTo("City General Hospital");
        // 800.00 base + (2.90 km * 20.00/km) = 858.00
        assertThat(pending.totalFare()).isEqualByComparingTo("858.00");
        verify(timeSlotRepository).incrementBookedCount(10L);
        verify(bookingRepository).save(any(Booking.class));
        verify(rideRepository).save(any(Ride.class));
    }

    @Test
    void confirmsPendingBooking() {
        TimeSlot slot = slot(10L, LocalDateTime.now().plusHours(1));
        Booking booking = Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .hospital(hospital())
                .patientName("Asha Verma")
                .patientPhone("9876543210")
                .homeAddress("12 Main Street")
                .houseAddress("House 12")
                .totalFare(new BigDecimal("800.00"))
                .mobilityNeed(MobilityNeed.WALKING)
                .status(BookingStatus.PENDING_PAYMENT)
                .createdAt(LocalDateTime.now())
                .build();
        Ride ride = Ride.builder().id(5L).booking(booking).slot(slot)
                .direction(Direction.HOME_TO_HOSPITAL).status(RideStatus.PENDING_PAYMENT).build();

        when(bookingRepository.findDetailedById(100L)).thenReturn(Optional.of(booking));
        when(rideRepository.findByBooking_Id(100L)).thenReturn(List.of(ride));
        when(rideMapper.toResponse(any(Ride.class))).thenReturn(
                new RideResponse(Direction.HOME_TO_HOSPITAL, slot.getStartTime(), slot.getEndTime()));
        when(bookingMapper.toResponse(any(Booking.class), eq("City General Hospital"), anyList(), any(PaymentMode.class)))
                .thenReturn(new BookingResponse(100L, "City General Hospital", "Asha Verma", "9876543210",
                        "12 Main Street", "House 12", 30.7415, 76.7685,
                        "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                        new BigDecimal("800.00"),
                        MobilityNeed.WALKING, List.of(), BookingStatus.CONFIRMED, "None",
                        LocalDateTime.of(2026, 11, 28, 7, 30), null, PaymentMode.PREPAID));

        BookingResponse response = service.confirmPaid(100L);

        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(ride.getStatus()).isEqualTo(RideStatus.CONFIRMED);
        verify(bookingRepository).save(booking);
    }

    @Test
    void cancellationReleasesReservedSlot() {
        TimeSlot slot = slot(10L, LocalDateTime.now().plusHours(1));
        Booking booking = Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .hospital(hospital())
                .status(BookingStatus.PENDING_PAYMENT)
                .build();
        Ride ride = Ride.builder().id(5L).booking(booking).slot(slot)
                .direction(Direction.HOME_TO_HOSPITAL).status(RideStatus.PENDING_PAYMENT).build();

        when(bookingRepository.findByIdAndCaretaker_Email(100L, EMAIL)).thenReturn(Optional.of(booking));
        when(rideRepository.findByBooking_Id(100L)).thenReturn(List.of(ride));

        service.cancelPending(EMAIL, 100L);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(ride.getStatus()).isEqualTo(RideStatus.CANCELLED);
        verify(timeSlotRepository).decrementBookedCount(10L);
    }

    @Test
    void throwsWhenSlotIsFull() {
        TimeSlot slot = slot(10L, LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(caretaker()));
        when(hospitalRepository.findById(2L)).thenReturn(Optional.of(hospital()));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(slot));
        when(rideRepository.existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(10L, EMAIL, RideStatus.CANCELLED)).thenReturn(false);
        when(timeSlotRepository.incrementBookedCount(10L)).thenReturn(0);

        assertThatThrownBy(() -> service.createPending(EMAIL, new BookingRequest(
                2L, "Asha Verma", "9876543210", "12 Main Street", "House 12", 30.7415, 76.7685,
                "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                MobilityNeed.WALKING, null,
                List.of(new RideRequest(Direction.HOME_TO_HOSPITAL, 10L)))))
                .isInstanceOf(SlotFullException.class)
                .hasMessage("Slot is full: 10");

        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void rejectsRoundTripWithReturnBeforePickup() {
        TimeSlot outbound = slot(10L, LocalDateTime.now().plusHours(2));
        TimeSlot inbound = slot(11L, LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(caretaker()));
        when(hospitalRepository.findById(2L)).thenReturn(Optional.of(hospital()));
        when(timeSlotRepository.findById(10L)).thenReturn(Optional.of(outbound));
        when(timeSlotRepository.findById(11L)).thenReturn(Optional.of(inbound));
        when(rideRepository.existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(10L, EMAIL, RideStatus.CANCELLED)).thenReturn(false);
        when(rideRepository.existsBySlotIdAndBooking_Caretaker_EmailAndStatusNot(11L, EMAIL, RideStatus.CANCELLED)).thenReturn(false);

        BookingRequest request = new BookingRequest(2L, "Asha Verma", "9876543210", "12 Main Street", "House 12",
                30.7415, 76.7685,
                "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                MobilityNeed.WHEELCHAIR, "", List.of(
                new RideRequest(Direction.HOME_TO_HOSPITAL, 10L),
                new RideRequest(Direction.HOSPITAL_TO_HOME, 11L)));

        assertThatThrownBy(() -> service.createPending(EMAIL, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return slot must start after the pickup slot ends");

        verify(timeSlotRepository, never()).incrementBookedCount(anyLong());
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void listsAllOrdersForAdmin() {
        Booking booking = Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .hospital(hospital())
                .status(BookingStatus.CONFIRMED)
                .createdAt(LocalDateTime.now())
                .build();
        BookingResponse response = confirmedResponse();

        when(bookingRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(booking));
        when(rideRepository.findAllByBookingIds(List.of(100L))).thenReturn(List.of());
        when(bookingMapper.toResponse(booking, "City General Hospital", List.of(), any(PaymentMode.class))).thenReturn(response);

        assertThat(service.listAllForAdmin()).containsExactly(response);
    }

    @Test
    void assignsEmployeeToOrder() {
        Booking booking = Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);
        when(rideRepository.findByBooking_Id(100L)).thenReturn(List.of());
        when(bookingMapper.toResponse(eq(booking), eq(null), anyList(), any(PaymentMode.class))).thenReturn(confirmedResponse("Ravi Kumar"));

        service.assignOrder(100L, "  Ravi Kumar  ");

        assertThat(booking.getAssignedTo()).isEqualTo("Ravi Kumar");
        verify(bookingRepository).save(booking);
    }

    @Test
    void updatesOrderStatus() {
        Booking booking = Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);
        when(rideRepository.findByBooking_Id(100L)).thenReturn(List.of());
        when(bookingMapper.toResponse(eq(booking), eq(null), anyList(), any(PaymentMode.class))).thenReturn(confirmedResponse(null));

        service.updateOrderStatus(100L, BookingStatus.ASSIGNED_PARTNER);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.ASSIGNED_PARTNER);
        verify(bookingRepository).save(booking);
    }

    @Test
    void listsBookingsAssignedToPartner() {
        Booking booking = assignedBooking();
        User partner = partner();
        BookingResponse response = confirmedResponse("Partner Name");

        when(userRepository.findByEmail("partner@example.com")).thenReturn(Optional.of(partner));
        when(bookingRepository.findAssignedToPartner("Partner Name", "partner@example.com"))
                .thenReturn(List.of(booking));
        when(rideRepository.findAllByBookingIds(List.of(100L))).thenReturn(List.of());
        when(bookingMapper.toResponse(booking, "City General Hospital", List.of(), any(PaymentMode.class))).thenReturn(response);

        assertThat(service.listAssignedForPartner(" Partner@Example.com ")).containsExactly(response);
    }

    @Test
    void getsAssignedBookingDetails() {
        Booking booking = assignedBooking();
        when(userRepository.findByEmail("partner@example.com")).thenReturn(Optional.of(partner()));
        when(bookingRepository.findAssignedByIdToPartner(100L, "Partner Name", "partner@example.com"))
                .thenReturn(Optional.of(booking));
        when(rideRepository.findByBooking_Id(100L)).thenReturn(List.of());
        when(bookingMapper.toResponse(eq(booking), eq("City General Hospital"), anyList(), any(PaymentMode.class)))
                .thenReturn(confirmedResponse("Partner Name"));

        BookingResponse response = service.getAssignedForPartner("partner@example.com", 100L);

        assertThat(response.assignedTo()).isEqualTo("Partner Name");
    }

    @Test
    void rejectsBookingNotAssignedToPartner() {
        when(userRepository.findByEmail("partner@example.com")).thenReturn(Optional.of(partner()));
        when(bookingRepository.findAssignedByIdToPartner(100L, "Partner Name", "partner@example.com"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAssignedForPartner("partner@example.com", 100L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Booking not found");
    }

    private Booking assignedBooking() {
        return Booking.builder()
                .id(100L)
                .caretaker(caretaker())
                .hospital(hospital())
                .status(BookingStatus.CONFIRMED)
                .assignedTo("Partner Name")
                .createdAt(LocalDateTime.of(2026, 11, 28, 7, 30))
                .build();
    }

    private User partner() {
        return User.builder()
                .id(2L)
                .name("Partner Name")
                .email("partner@example.com")
                .role(Role.PARTNER)
                .build();
    }

    private BookingResponse confirmedResponse() {
        return confirmedResponse(null);
    }

    private BookingResponse confirmedResponse(String assignedTo) {
        return new BookingResponse(100L, "City General Hospital", "Asha Verma", "9876543210",
                "12 Main Street", "House 12", 30.7415, 76.7685,
                "PGI, Sector 12, Chandigarh", "Gate 2, PGI", 30.7670, 76.7750,
                new BigDecimal("800.00"), MobilityNeed.WALKING, List.of(), BookingStatus.CONFIRMED, "None",
                LocalDateTime.of(2026, 11, 28, 7, 30), assignedTo, PaymentMode.COLLECT);
    }

    private User caretaker() {
        return User.builder()
                .id(1L)
                .name("Rahul Verma")
                .email(EMAIL)
                .phone("9876543210")
                .password("hash")
                .role(Role.CARETAKER)
                .build();
    }

    private Hospital hospital() {
        return Hospital.builder()
                .id(2L)
                .name("City General Hospital")
                .address("100 Health Avenue")
                .city("Bengaluru")
                .build();
    }

    private TimeSlot slot(Long id, LocalDateTime startTime) {
        return TimeSlot.builder()
                .id(id)
                .startTime(startTime)
                .endTime(startTime.plusHours(2))
                .capacity(3)
                .bookedCount(0)
                .build();
    }
}
