package com.tutorsync.session.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.util.UUID;

@FeignClient(name = "booking-service")
public interface BookingClient {

    @GetMapping("/api/bookings/internal/{id}")
    BookingSummary getBooking(@PathVariable("id") UUID id);

    @PutMapping("/api/bookings/internal/{id}/complete")
    void completeBooking(@PathVariable("id") UUID id);

    record BookingSummary(UUID id, UUID studentId, UUID tutorId, String status) {
    }
}
