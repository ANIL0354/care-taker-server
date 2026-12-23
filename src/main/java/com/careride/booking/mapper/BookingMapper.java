package com.careride.booking.mapper;

import com.careride.booking.dto.BookingResponse;
import com.careride.booking.dto.PaymentMode;
import com.careride.booking.dto.RideResponse;
import com.careride.booking.entity.Booking;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    @Mapping(target = "id", source = "booking.id")
    @Mapping(target = "hospitalName", source = "hospitalName")
    @Mapping(target = "patientName", source = "booking.patientName")
    @Mapping(target = "patientPhone", source = "booking.patientPhone")
    @Mapping(target = "homeAddress", source = "booking.homeAddress")
    @Mapping(target = "houseAddress", source = "booking.houseAddress")
    @Mapping(target = "patientLatitude", source = "booking.patientLatitude")
    @Mapping(target = "patientLongitude", source = "booking.patientLongitude")
    @Mapping(target = "dropAddress", source = "booking.dropAddress")
    @Mapping(target = "dropHouseAddress", source = "booking.dropHouseAddress")
    @Mapping(target = "dropLatitude", source = "booking.dropLatitude")
    @Mapping(target = "dropLongitude", source = "booking.dropLongitude")
    @Mapping(target = "totalFare", source = "booking.totalFare")
    @Mapping(target = "mobilityNeed", source = "booking.mobilityNeed")
    @Mapping(target = "rides", source = "rides")
    @Mapping(target = "status", source = "booking.status")
    @Mapping(target = "notes", source = "booking.notes")
    @Mapping(target = "createdAt", source = "booking.createdAt")
    @Mapping(target = "assignedTo", source = "booking.assignedTo")
    @Mapping(target = "paymentMode", source = "paymentMode")
    BookingResponse toResponse(Booking booking, String hospitalName, List<RideResponse> rides, PaymentMode paymentMode);
}
