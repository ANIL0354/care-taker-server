package com.careride.booking.service;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;

import java.util.List;

public interface BookingService {

    BookingResponse book(String caretakerEmail, BookingRequest request);

    List<BookingResponse> listForCaretaker(String caretakerEmail);
}
