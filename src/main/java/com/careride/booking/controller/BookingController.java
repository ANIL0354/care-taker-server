package com.careride.booking.controller;

import com.careride.booking.dto.BookingRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.booking.service.BookingService;
import com.careride.common.exception.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Bookings", description = "Create and list patient transport bookings")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @PreAuthorize("hasRole('CARETAKER')")
    @Operation(summary = "Create a cash booking",
            description = "Reserves the requested slots and confirms the booking for cash payment.")
    public BookingResponse createCashBooking(
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication,
            @Valid @RequestBody BookingRequest request) {
        return bookingService.confirmCash(authentication.getName(), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('CARETAKER')")
    @Operation(summary = "List my bookings", description = "Returns all bookings for the authenticated caretaker, newest first. Requires CARETAKER role and JWT Bearer token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Bookings returned successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Authenticated user is not a CARETAKER",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public List<BookingResponse> listMine(@io.swagger.v3.oas.annotations.Parameter(hidden = true) Authentication authentication) {
        return bookingService.listForCaretaker(authentication.getName());
    }
}
