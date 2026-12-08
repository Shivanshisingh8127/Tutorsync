package com.tutorsync.payment.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "booking-service")
public interface BookingClient {

    @GetMapping("/api/bookings/internal/{id}")
    BookingSummary getBooking(@PathVariable("id") UUID id);

    @PutMapping("/api/bookings/internal/{id}/confirm")
    void confirmBooking(@PathVariable("id") UUID id);

    record BookingSummary(UUID id, UUID studentId, UUID tutorId, BigDecimal totalAmount, String status) {
    }
}
