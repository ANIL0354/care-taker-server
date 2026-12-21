package com.careride.booking.service;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.PendingBooking;
import com.careride.booking.entity.BookingStatus;

import java.util.List;

public interface BookingService {

    PendingBooking createPending(String caretakerEmail, BookingRequest request);

    BookingResponse confirmPaid(Long bookingId);

    BookingResponse confirmCash(String caretakerEmail, BookingRequest request);

    void cancelPending(String caretakerEmail, Long bookingId);

    void releasePending(Long bookingId);

    List<BookingResponse> listForCaretaker(String caretakerEmail);

    List<BookingResponse> listAllForAdmin();

    BookingResponse assignOrder(Long bookingId, String assignedTo);

    BookingResponse updateOrderStatus(Long bookingId, BookingStatus status);

    List<BookingResponse> listAssignedForPartner(String partnerEmail);

    BookingResponse getAssignedForPartner(String partnerEmail, Long bookingId);
}
