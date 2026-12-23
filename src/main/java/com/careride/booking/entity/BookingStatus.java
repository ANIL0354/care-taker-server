package com.careride.booking.entity;

public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    PAYMENT_FAILED,
    CANCELLED,
    WAITING_TO_BE_ASSIGNED,
    ASSIGNED_PARTNER,
    COMPLETED
}
