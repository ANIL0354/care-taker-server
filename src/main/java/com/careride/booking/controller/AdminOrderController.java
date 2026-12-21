package com.careride.booking.controller;

import com.careride.booking.dto.AssignOrderRequest;
import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.UpdateOrderStatusRequest;
import com.careride.booking.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Orders", description = "List orders and manage status and employee assignment")
public class AdminOrderController {

    private final BookingService bookingService;

    @GetMapping
    @Operation(summary = "List all orders", description = "Returns every booking, newest first. Requires ADMIN role.")
    public List<BookingResponse> listOrders() {
        return bookingService.listAllForAdmin();
    }

    @PatchMapping("/{id}/assign")
    @Operation(summary = "Assign an employee", description = "Sets the employee assigned to an order.")
    public BookingResponse assignOrder(@PathVariable Long id, @Valid @RequestBody AssignOrderRequest request) {
        return bookingService.assignOrder(id, request.assignedTo());
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update order status", description = "Changes the status of an order.")
    public BookingResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest request) {
        return bookingService.updateOrderStatus(id, request.status());
    }
}
