package com.careride.booking.controller;

import com.careride.booking.dto.BookingResponse;
import com.careride.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/partner/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PARTNER')")
@Tag(name = "Partner Bookings", description = "Bookings assigned to the authenticated partner")
public class PartnerBookingController {

    private final BookingService bookingService;

    @GetMapping("/assigned")
    @Operation(summary = "List assigned bookings", description = "Returns bookings assigned to the authenticated partner, newest first.")
    public List<BookingResponse> listAssigned(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication) {
        return bookingService.listAssignedForPartner(authentication.getName());
    }

    @GetMapping("/{id}/assigned")
    @Operation(summary = "Get assigned booking details", description = "Returns one assigned booking with all ride details.")
    public BookingResponse getAssignedBooking(
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication) {
        return bookingService.getAssignedForPartner(authentication.getName(), id);
    }
}
